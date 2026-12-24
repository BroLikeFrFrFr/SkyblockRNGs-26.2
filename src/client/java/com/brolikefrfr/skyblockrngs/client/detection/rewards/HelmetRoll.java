package com.brolikefrfr.skyblockrngs.client.detection.rewards;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

/**
 * What the High Class Archfiend Helmet did to a drop: it doubles half of them and deletes the others.
 *
 * @param reward the item and how many there were before the helmet, or null for "this item" below a dye announcement
 */
public record HelmetRoll(boolean doubled, Reward reward) {
	/** Whether this is about {@code drop}. */
	boolean matches(Drop drop) {
		RngItem dropped = drop.item();

		if (reward == null) {
			return dropped != null ? dropped.kind() == RngItem.Kind.DYE : drop.name().endsWith(" Dye");
		}

		RngItem item = reward.item();
		return item != null && item == dropped || reward.name().equalsIgnoreCase(drop.name());
	}

	/** The drop when only the helmet told about it. */
	public Drop drop() {
		Drop drop = reward.toDrop(reward.item());
		return apply(drop, drop.quantity());
	}

	/** @param amount how many there were before the helmet */
	Drop apply(Drop drop, int amount) {
		return doubled ? drop.withQuantity(2 * amount) : drop.withQuantity(amount).asDeleted();
	}
}