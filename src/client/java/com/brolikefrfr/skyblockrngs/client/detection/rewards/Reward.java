package com.brolikefrfr.skyblockrngs.client.detection.rewards;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.DropClass;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

/**
 * What a chat message said about a reward, before it is matched with the item list and the inventory.
 *
 * @param context the title and the whole message, which may tell where it came from
 */
public record Reward(String name, int nameColor, String title, int titleColor, DropClass dropClass, int quantity, String magicFind, Drop.Origin origin,
		boolean lootshare, String helped, boolean meter, String context) {
	public static final String UNNAMED_BOOK = "Enchanted Book";

	/** Slayer and Diana messages do not say which book dropped. */
	public boolean isUnnamedBook() {
		return name.equalsIgnoreCase(UNNAMED_BOOK);
	}

	public Reward withQuantity(int amount) {
		return new Reward(name, nameColor, title, titleColor, dropClass, amount, magicFind, origin, lootshare, helped, meter, context);
	}

	public Reward withMagicFind(String text) {
		return new Reward(name, nameColor, title, titleColor, dropClass, quantity, text, origin, lootshare, helped, meter, context);
	}

	public RngItem item() {
		RngItem item = Registry.byName(name, nameColor, origin == Drop.Origin.PET);
		return item != null || origin == Drop.Origin.PET ? item : Registry.byName(name, nameColor, true);
	}

	public Drop toDrop(RngItem item) {
		boolean many = quantity > 1;
		return new Drop(item, item != null ? item.name() : name, nameColor, title, titleColor >= 0 ? titleColor : 0xFFAA00, dropClass, many ? quantity : 1,
				magicFind, origin, lootshare, meter, helped, null, null).withContext(context, null);
	}
}
