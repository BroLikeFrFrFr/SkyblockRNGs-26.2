package com.brolikefrfr.skyblockrngs.client.detection.rewards;

import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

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
 */
public final class RewardProcessor {
	private static final long MERGE_TIME = 3000;

	private static final class Announced {
		final String key;
		final long time;
		final Set<Drop.Origin> origins;
		int itemsLeft;

		Announced(Drop drop, long time) {
			key = drop.key();
			this.time = time;
			origins = EnumSet.of(drop.origin());
			itemsLeft = drop.quantity();
		}
	}

	private record Waiting(Reward reward, long until) {
	}

	private final InventoryTracker inventory;
	private final Consumer<Drop> output;
	private final List<Announced> announced = new ArrayList<>();
	private final List<Waiting> waiting = new ArrayList<>();

	public RewardProcessor(InventoryTracker inventory, Consumer<Drop> output) {
		this.inventory = inventory;
		this.output = output;
	}

	public void reset() {
		announced.clear();
		waiting.clear();
	}

	public void onReward(Reward reward, long now, long window, boolean identifyBooks) {
		if (reward.isUnnamedBook() && identifyBooks) {
			InventoryTracker.Gain gain = inventory.takeBook(now, window);

			if (gain != null) {
				identified(reward, gain, now);
			} else {
				waiting.add(new Waiting(reward, now + window));
			}

			return;
		}

		RngItem item = reward.item();
		Drop drop = reward.toDrop(item);

		if (item != null) {
			InventoryTracker.Gain gain = inventory.take(item.skyblockId(), now, window);

			if (gain != null && gain.stack() != null) {
				drop = drop.withStack(gain.stack());
			}
		}

		report(drop, now);
	}

	/** @param unannounced also report listed items that arrived without any message */
	public void onGains(Deque<InventoryTracker.Gain> gains, long now, boolean unannounced) {
		for (InventoryTracker.Gain gain : gains) {
			if (!waiting.isEmpty() && !gain.menu() && InventoryTracker.isBook(gain.id()) && inventory.take(gain.id(), now, MERGE_TIME) != null) {
				identified(waiting.removeFirst().reward, gain, now);
				continue;
			}

			RngItem item = Registry.bySkyblockId(gain.id());

			if (item != null && !gain.menu() && !explained(item, gain.count(), now) && unannounced) {
				Drop drop = new Drop(item, item.name(), item.rarityColor(), "NEW ITEM!", item.rarityColor(), null, gain.count(), null,
						Drop.Origin.INVENTORY, false, false, null, gain.stack(), null);
				report(drop, now);
			}
		}
	}

	/** Gives up on books that never arrived. They are reported without knowing which book it was. */
	public void tick(long now) {
		for (Iterator<Waiting> it = waiting.iterator(); it.hasNext();) {
			Waiting next = it.next();

			if (now > next.until) {
				it.remove();
				report(next.reward.toDrop(null), now);
			}
		}

		announced.removeIf(a -> now - a.time > MERGE_TIME * 4);
	}

	private void identified(Reward reward, InventoryTracker.Gain gain, long now) {
		report(reward.toDrop(null).identified(Registry.bySkyblockId(gain.id()), gain.stack()), now);
	}

	/** Whether a message already told about these items. */
	private boolean explained(RngItem item, int count, long now) {
		for (Announced a : announced) {
			if (a.key.equals(item.id()) && a.itemsLeft > 0 && now - a.time <= MERGE_TIME * 4) {
				a.itemsLeft -= count;
				return true;
			}
		}

		return false;
	}

	private void report(Drop drop, long now) {
		for (Announced a : announced) {
			if (a.key.equals(drop.key()) && now - a.time <= MERGE_TIME && a.origins.add(drop.origin())) {
				return;
			}
		}

		announced.add(new Announced(drop, now));
		output.accept(drop);
	}
}
