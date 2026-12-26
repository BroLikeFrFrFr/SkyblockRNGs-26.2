package com.brolikefrfr.skyblockrngs.client.detection.rewards;

import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.inventory.InventoryTracker;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

/**
 * Turns messages and inventory changes into drops, each reported once.
 *
 * <p>The same reward is often announced in several ways, for example by a drop message, a server-wide
 * announcement and the item itself. Those are merged. Two messages of the same kind are two real drops, so there
 * is no general cooldown.
 *
 * <p>The High Class Archfiend Helmet doubles or deletes a drop, and says so in a message after the drop message. So a
 * drop is held for a moment until that message had time to arrive.
 */
public final class RewardProcessor {
	private static final long MERGE_TIME = 3000;
	/** The mob may die a moment after its drop message. */
	private static final long KNOWN_WAIT = 100;

	private static final class Announced {
		Drop drop;
		final long time;
		final Set<Drop.Origin> origins;
		int itemsLeft;
		/** What the helmet did was read from the player's own message, or from the announcement of a dye. */
		boolean rolled;
		boolean rolledInAnnouncement;

		Announced(Drop drop, long time) {
			this.drop = drop;
			this.time = time;
			origins = EnumSet.of(drop.origin());
			itemsLeft = drop.quantity();
		}
	}

	private static final class Waiting {
		final Reward reward;
		final long since;
		final long until;
		/** The helmet already doubled this book, whichever it is. */
		boolean doubled;

		Waiting(Reward reward, long since, long until) {
			this.reward = reward;
			this.since = since;
			this.until = until;
		}
	}

	/** A drop that waits for the helmet. Of several items at once, each may be doubled or deleted. */
	private static final class Held {
		final Announced from;
		final long until;
		int open;
		int kept;
		int deleted;
		HelmetRoll deletion;

		Held(Announced from, long until) {
			this.from = from;
			this.until = until;
			open = from.drop.quantity();
		}
	}

	private final InventoryTracker inventory;
	private final Consumer<Drop> output;
	private final Consumer<Drop> expected;
	private final ToLongFunction<Drop> hold;
	private Supplier<RngItem> onlyBook = () -> null;
	private final List<Announced> announced = new ArrayList<>();
	private final List<Waiting> waiting = new ArrayList<>();
	private final List<Held> held = new ArrayList<>();
	/** Pets whose message does not tell which of two rarities it was. */
	private final List<Waiting> pets = new ArrayList<>();

	/**
	 * @param expected gets a drop as soon as it is known, when it still waits
	 * @param hold     how long a drop waits for the helmet, or for what tells where it came from, in milliseconds
	 */
	public RewardProcessor(InventoryTracker inventory, Consumer<Drop> output, Consumer<Drop> expected, ToLongFunction<Drop> hold) {
		this.inventory = inventory;
		this.output = output;
		this.expected = expected;
		this.hold = hold;
	}

	/** @param supplier gives the book that a message without a name must be about, or null when it could be several */
	public RewardProcessor withOnlyBook(Supplier<RngItem> supplier) {
		onlyBook = supplier;
		return this;
	}

	/** Forgets everything. Drops that only waited for the helmet are still reported. */
	public void reset() {
		List<Held> last = List.copyOf(held);
		held.clear();
		last.forEach(this::finish);
		announced.clear();
		waiting.clear();
		pets.clear();
	}

	public void onReward(Reward reward, long now, long window, boolean identifyBooks) {
		if (reward.isUnnamedBook() && identifyBooks) {
			InventoryTracker.Gain gain = inventory.takeBook(now, window);

			if (gain != null) {
				report(identify(reward, gain), now, now);
			} else {
				waiting.add(new Waiting(reward, now, now + window));
			}

			return;
		}

		RngItem item = reward.item();

		if (!Registry.lookalikes(item).isEmpty()) {
			onPet(reward, item, now, window);
			return;
		}

		Drop drop = reward.toDrop(item);

		if (item != null) {
			InventoryTracker.Gain gain = inventory.take(item.skyblockId(), now, window);

			if (gain != null && gain.stack() != null) {
				drop = drop.withStack(gain.stack());
			}
		}

		report(drop, now, now);
	}

	/** Which rarity it is shows in the inventory. When it never gets there, the more likely one counts. */
	private void onPet(Reward reward, RngItem item, long now, long window) {
		if (pets.stream().anyMatch(p -> p.reward.origin() != reward.origin() && same(p.reward.item(), item))) {
			return;
		}

		for (Announced a : announced) {
			if (same(a.drop.item(), item) && now - a.time <= MERGE_TIME && a.origins.add(reward.origin())) {
				return;
			}
		}

		List<RngItem> all = new ArrayList<>(Registry.lookalikes(item));
		all.addFirst(item);

		for (RngItem i : all) {
			InventoryTracker.Gain gain = inventory.take(i.skyblockId(), now, window);

			if (gain != null) {
				report(reward.toDrop(i).withStack(gain.stack()), now, now);
				return;
			}
		}

		pets.add(new Waiting(reward, now, now + window));
	}

	private static boolean same(RngItem one, RngItem other) {
		return one != null && (one.equals(other) || Registry.lookalikes(one).contains(other));
	}

	/** A message that tells the chance of the last dye. @return whether there was one waiting for it */
	public boolean onChance(String text, String magicFind) {
		for (Held h : held.reversed()) {
			if (h.from.drop.origin() == Drop.Origin.DYE) {
				h.from.drop = h.from.drop.withContext(text, magicFind);
				return true;
			}
		}

		return false;
	}

	/** Changes the drop that the helmet message is about. Without such a drop the message itself is one. */
	public void onRoll(HelmetRoll roll, long now, long window, boolean identifyBooks) {
		if (applyToHeld(roll) || applyToBook(roll, now) || repeated(roll, now) || applyLate(roll, now) || roll.reward() == null) {
			return;
		}

		if (roll.reward().isUnnamedBook() && identifyBooks && roll.doubled()) {
			// Which book it is shows when it arrives.
			Waiting book = new Waiting(roll.reward(), now, now + window);
			book.doubled = true;
			waiting.add(book);
			return;
		}

		rolled(roll.drop(), roll, now);
	}

	private boolean applyToHeld(HelmetRoll roll) {
		List<Held> matching = held.stream().filter(h -> roll.matches(h.from.drop)).toList();

		if (matching.isEmpty()) {
			return false;
		}

		// Two of the same item can be one message for two, or one message each.
		int left = roll.reward() == null ? matching.getFirst().open : roll.reward().quantity();

		for (int i = 0; i < matching.size() && left > 0; i++) {
			Held h = matching.get(i);
			int amount = Math.min(h.open, left);
			h.open -= amount;
			left -= amount;

			if (i == matching.size() - 1) {
				// The helmet knows better how many there were.
				amount += left;
			}

			if (roll.doubled()) {
				h.kept += 2 * amount;
			} else {
				h.deleted += amount;
				h.deletion = roll;
			}

			mark(h.from, roll);

			if (h.open == 0) {
				held.remove(h);
				finish(h);
			}
		}

		return true;
	}

	/** The drop message does not name a book, but the message of the helmet may. */
	private boolean applyToBook(HelmetRoll roll, long now) {
		if (roll.reward() == null || waiting.isEmpty()) {
			return false;
		}

		RngItem item = roll.reward().item();
		boolean unnamed = roll.reward().isUnnamedBook();
		Waiting book = waiting.stream().filter(w -> !w.doubled).findFirst().orElse(null);

		if (book == null || !unnamed && (item == null || item.kind() != RngItem.Kind.BOOK)) {
			return false;
		}

		if (unnamed && roll.doubled()) {
			book.doubled = true;
			return true;
		}

		waiting.remove(book);
		Drop drop = book.reward.toDrop(null);
		rolled(roll.apply(unnamed ? drop : drop.identified(item, null), roll.reward().quantity()), roll, now);
		return true;
	}

	/** A dye is announced to everyone and to its owner. The second message tells nothing new. */
	private boolean repeated(HelmetRoll roll, long now) {
		for (Announced a : announced) {
			boolean here = roll.reward() == null ? a.rolledInAnnouncement : a.rolled;
			boolean other = roll.reward() == null ? a.rolled : a.rolledInAnnouncement;

			if (other && !here && roll.matches(a.drop) && now - a.time <= MERGE_TIME) {
				mark(a, roll);
				return true;
			}
		}

		return false;
	}

	/** The drop did not wait long enough and was already shown, so only the change is reported. */
	private boolean applyLate(HelmetRoll roll, long now) {
		for (Announced a : announced) {
			if (!a.rolled && !a.rolledInAnnouncement && roll.matches(a.drop) && now - a.time <= MERGE_TIME) {
				mark(a, roll);

				if (!roll.doubled()) {
					output.accept(a.drop.asDeleted());
				} else if (a.drop.origin() != Drop.Origin.INVENTORY) {
					// The inventory already showed both.
					a.itemsLeft += a.drop.quantity();
					output.accept(a.drop);
				}

				return true;
			}
		}

		return false;
	}

	private void rolled(Drop drop, HelmetRoll roll, long now) {
		Announced a = new Announced(drop, now);
		mark(a, roll);
		announced.add(a);
		output.accept(drop);
	}

	private static void mark(Announced a, HelmetRoll roll) {
		if (roll.reward() == null) {
			a.rolledInAnnouncement = true;
		} else {
			a.rolled = true;
		}
	}

	private void finish(Held h) {
		int amount = h.kept + h.open;
		h.from.itemsLeft = amount;

		if (amount > 0) {
			output.accept(h.from.drop.withQuantity(amount));
		}

		if (h.deleted > 0) {
			output.accept(h.deletion.apply(h.from.drop, h.deleted));
		}
	}

	/** @param unannounced also report listed items that arrived without any message */
	public void onGains(Deque<InventoryTracker.Gain> gains, long now, boolean unannounced) {
		for (InventoryTracker.Gain gain : gains) {
			if (!waiting.isEmpty() && !gain.menu() && InventoryTracker.isBook(gain.id()) && inventory.take(gain.id(), now, MERGE_TIME) != null) {
				arrived(waiting.removeFirst(), gain, now);
				continue;
			}

			RngItem item = Registry.bySkyblockId(gain.id());
			Waiting pet = gain.menu() ? null : pets.stream().filter(p -> same(p.reward.item(), item)).findFirst().orElse(null);

			if (pet != null && inventory.take(gain.id(), now, MERGE_TIME) != null) {
				pets.remove(pet);
				report(pet.reward.toDrop(item).withStack(gain.stack()), now, pet.since);
				continue;
			}

			if (item != null && !gain.menu() && !explained(item, gain.count(), now) && unannounced) {
				Drop drop = new Drop(item, item.name(), item.rarityColor(), "NEW ITEM!", item.rarityColor(), null, gain.count(), null,
						Drop.Origin.INVENTORY, false, false, null, gain.stack(), null);
				report(drop, now, now);
			}
		}
	}

	/**
	 * Gives up on books that never arrived, which are reported without knowing which book it was, and on drops that the
	 * helmet did not touch.
	 */
	public void tick(long now) {
		for (Iterator<Waiting> it = waiting.iterator(); it.hasNext();) {
			Waiting next = it.next();

			if (now > next.until || now - next.since >= KNOWN_WAIT && onlyBook.get() != null) {
				it.remove();
				arrived(next, null, now);
			}
		}

		for (Waiting next : List.copyOf(pets)) {
			if (now > next.until) {
				pets.remove(next);
				report(next.reward.toDrop(next.reward.item()), now, next.since);
			}
		}

		for (Held h : List.copyOf(held)) {
			if (now >= h.until) {
				held.remove(h);
				finish(h);
			}
		}

		announced.removeIf(a -> now - a.time > MERGE_TIME * 4);
	}

	/** @param gain null when it never came */
	private void arrived(Waiting book, InventoryTracker.Gain gain, long now) {
		RngItem only = gain == null ? onlyBook.get() : null;
		Drop drop = gain != null ? identify(book.reward, gain) : only != null ? book.reward.toDrop(null).identified(only, null) : book.reward.toDrop(null);

		if (book.doubled) {
			HelmetRoll roll = new HelmetRoll(true, book.reward);
			rolled(roll.apply(drop, drop.quantity()), roll, now);
		} else {
			report(drop, now, book.since);
		}
	}

	private static Drop identify(Reward reward, InventoryTracker.Gain gain) {
		return reward.toDrop(null).identified(Registry.bySkyblockId(gain.id()), gain.stack());
	}

	/** Whether a message already told about these items. */
	private boolean explained(RngItem item, int count, long now) {
		for (Announced a : announced) {
			if ((a.drop.key().equals(item.id()) || same(a.drop.item(), item)) && a.itemsLeft > 0 && now - a.time <= MERGE_TIME * 4) {
				a.itemsLeft -= count;
				return true;
			}
		}

		return false;
	}

	/** @param since when the message came that the helmet's message follows */
	private void report(Drop drop, long now, long since) {
		for (Announced a : announced) {
			if (a.drop.key().equals(drop.key()) && now - a.time <= MERGE_TIME && a.origins.add(drop.origin())) {
				// Only a drop that still waits can use what the second message told.
				a.drop = a.drop.withContext(drop.context(), drop.magicFind());
				return;
			}
		}

		Announced a = new Announced(drop, now);
		announced.add(a);
		long until = since + hold.applyAsLong(drop);

		// What is in the inventory is what the helmet left.
		if (until <= now || drop.origin() == Drop.Origin.INVENTORY) {
			output.accept(drop);
		} else {
			held.add(new Held(a, until));
			expected.accept(drop);
		}
	}
}