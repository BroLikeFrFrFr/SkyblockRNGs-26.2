package com.brolikefrfr.skyblockrngs.client.detection.inventory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Knows which SkyBlock items were added to the inventory. The inventory is only read after the server changed
 * it. After joining or changing island the contents become a new starting point and nothing counts as new.
 */
public final class InventoryTracker {
	public static final InventoryTracker INSTANCE = new InventoryTracker();
	private static final long SETTLE_TIME = 3000;
	private static final long KEEP_GAINS = 10_000;

	/** @param menu whether a menu was open, so the item may have been moved, bought or claimed */
	public record Gain(String id, int count, long time, boolean menu, ItemStack stack) {
	}

	private final Map<String, Integer> counts = new HashMap<>();
	private final Map<String, ItemStack> stacks = new HashMap<>();
	private final Deque<Gain> gains = new ArrayDeque<>();
	/** Items that left the inventory; getting them back is not a drop. */
	private final Set<String> returned = new HashSet<>();
	private long settledAt;
	private long menuUntil;
	private boolean changed;

	public void markChanged() {
		changed = true;
	}

	/** Starts again with whatever is in the inventory shortly after {@code now}. */
	public void reset(long now) {
		settledAt = now + SETTLE_TIME;
		counts.clear();
		stacks.clear();
		gains.clear();
		returned.clear();
		changed = true;
	}

	/** Called every tick; does nothing unless the inventory changed. @return new items, or an empty queue */
	public Deque<Gain> tick(Minecraft client, long now) {
		boolean menu = client.gui.screen() instanceof AbstractContainerScreen<?>;

		if (menu) {
			menuUntil = now + 1000;
		}

		if (!changed || client.player == null) {
			return new ArrayDeque<>();
		}

		changed = false;
		Map<String, Integer> next = new HashMap<>();
		stacks.clear();
		Inventory inventory = client.player.getInventory();

		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			add(next, inventory.getItem(slot));
		}

		add(next, client.player.containerMenu.getCarried());
		return update(next, now, now < menuUntil);
	}

	private void add(Map<String, Integer> into, ItemStack stack) {
		String id = stack.isEmpty() ? null : ItemStacks.skyblockId(stack);

		if (id != null) {
			into.merge(id, stack.getCount(), Integer::sum);
			stacks.putIfAbsent(id, stack);
		}
	}

	/** Compares the inventory with the last known one. Does not use Minecraft, so that it can be tested. */
	public Deque<Gain> update(Map<String, Integer> next, long now, boolean menu) {
		Deque<Gain> found = new ArrayDeque<>();

		if (now >= settledAt) {
			next.forEach((id, count) -> {
				int more = count - counts.getOrDefault(id, 0);

				if (more > 0) {
					boolean back = returned.remove(id);
					ItemStack stack = stacks.get(id);
					found.add(new Gain(id, more, now, menu || back, stack == null ? null : stack.copy()));
				}
			});
			counts.forEach((id, count) -> {
				if (next.getOrDefault(id, 0) < count && Registry.bySkyblockId(id) != null) {
					returned.add(id);
				}
			});
		}

		counts.clear();
		counts.putAll(next);
		gains.addAll(found);

		while (!gains.isEmpty() && now - gains.getFirst().time > KEEP_GAINS) {
			gains.removeFirst();
		}

		return found;
	}

	/** Takes the oldest recent gain of {@code id}, so that one item can only explain one message. */
	public Gain take(String id, long now, long window) {
		for (Iterator<Gain> it = gains.iterator(); it.hasNext();) {
			Gain gain = it.next();

			if (now - gain.time <= window && gain.id.equals(id)) {
				it.remove();
				return gain;
			}
		}

		return null;
	}

	/** Takes the newest listed book that arrived recently. */
	public Gain takeBook(long now, long window) {
		for (Iterator<Gain> it = gains.descendingIterator(); it.hasNext();) {
			Gain gain = it.next();

			if (now - gain.time <= window && !gain.menu && isBook(gain.id)) {
				it.remove();
				return gain;
			}
		}

		return null;
	}

	public static boolean isBook(String id) {
		var item = Registry.bySkyblockId(id);
		return item != null && item.kind() == com.brolikefrfr.skyblockrngs.client.registry.RngItem.Kind.BOOK;
	}
}
