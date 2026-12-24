package com.brolikefrfr.skyblockrngs.client.detection;

import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

import net.minecraft.world.item.ItemStack;

/**
 * One reward, either detected or made by a test command.
 *
 * @param item       the listed item, or null when the reward is not in the list
 * @param name       name to show
 * @param nameColor  colour of the name in chat, or -1
 * @param title      for example "VERY RARE DROP!"
 * @param titleColor colour of the title
 * @param dropClass  the class from the title, or null when the message had none
 * @param magicFind  as written by the game, for example "208%", or null
 * @param origin     what kind of message it came from
 * @param helped     the player who was helped, for loot share, or null
 * @param stack      the real item from the inventory, or null
 * @param label      shown at the top of the screen, for example "TEST"; null for a real drop. Labelled drops
 *                   never reach the history.
* @param base       base chance in percent from the mob that dropped it, or 0 for the best chance of the item
 * @param deleted    whether the High Class Archfiend Helmet took it away, so the player never got it
 */
public record Drop(RngItem item, String name, int nameColor, String title, int titleColor, DropClass dropClass, int quantity, String magicFind,
		Origin origin, boolean lootshare, boolean meter, String helped, ItemStack stack, String label, double base, boolean deleted) {
	private static final int RED = 0xFF5555;

	public Drop(RngItem item, String name, int nameColor, String title, int titleColor, DropClass dropClass, int quantity, String magicFind,
			Origin origin, boolean lootshare, boolean meter, String helped, ItemStack stack, String label) {
		this(item, name, nameColor, title, titleColor, dropClass, quantity, magicFind, origin, lootshare, meter, helped, stack, label, 0, false);
	}

	public enum Origin { DROP, PET, DYE, CHEST, CATCH, CROP, REWARD, INVENTORY, SACK, HELMET }

	public static Drop test(RngItem item) {
		return sample(item, "TEST");
	}

	private static Drop sample(RngItem item, String label) {
		DropClass dropClass = switch (item.rarityClass()) {
			case ULTRA -> DropClass.INSANE;
			case RARE -> DropClass.CRAZY_RARE;
			case COMMON -> DropClass.RARE;
		};
		boolean dye = item.kind() == RngItem.Kind.DYE;
		return new Drop(item, item.name(), item.rarityColor(), dye ? "WOW!" : dropClass.title, dropClass.color, dropClass, 1, null,
				dye ? Origin.DYE : item.kind() == RngItem.Kind.PET ? Origin.PET : Origin.DROP, false, false, null, null, label);
	}

	/** Whether this is anything but a real drop. */
	public boolean test() {
		return label != null;
	}

	public Drop withLootshare() {
		return new Drop(item, name, nameColor, title, titleColor, dropClass, quantity, magicFind, origin, true, meter, helped, stack, label, base, deleted);
	}

	public Drop withMeter() {
		return new Drop(item, name, nameColor, title, titleColor, dropClass, quantity, magicFind, origin, lootshare, true, helped, stack, label, base, deleted);
	}

	public Drop withQuantity(int amount) {
		return new Drop(item, name, nameColor, title, titleColor, dropClass, amount, magicFind, origin, lootshare, meter, helped, stack, label, base, deleted);
	}

	public Drop withStack(ItemStack real) {
		return new Drop(item, name, nameColor, title, titleColor, dropClass, quantity, magicFind, origin, lootshare, meter, helped, real, label, base, deleted);
	}

	public Drop withLabel(String text) {
		return new Drop(item, name, nameColor, title, titleColor, dropClass, quantity, magicFind, origin, lootshare, meter, helped, stack, text, base, deleted);
	}

	/** This drop after the High Class Archfiend Helmet deleted it. */
	public Drop asDeleted() {
		return new Drop(item, name, nameColor, "WOMP WOMP!", RED, dropClass, quantity, magicFind, origin, lootshare, meter, helped, stack, label, base, true);
	}

	public Drop withChance(double percent, String magicFindText) {
		return new Drop(item, name, nameColor, title, titleColor, dropClass, quantity, magicFindText, origin, lootshare, meter, helped, stack, label, percent, deleted);
	}

	/** The chance of this drop in percent with the Magic Find it had, or 0 when it is not known or it came from the RNG Meter. */
	public double chance() {
		double percent = base > 0 ? base : item != null ? item.chance() : 0;
		return percent <= 0 || meter ? 0 : MagicFind.chance(item, percent, MagicFind.parse(magicFind));
	}

	public Drop identified(RngItem found, ItemStack real) {
		return new Drop(found, found.name(), found.rarityColor(), title, titleColor, dropClass, quantity, magicFind, origin, lootshare, meter, helped, real, label, base, deleted);
	}

	public ItemStack icon() {
		return stack != null ? stack : item != null ? ItemStacks.of(item) : ItemStacks.unknown();
	}

	public String key() {
		return item != null ? item.id() : name.toLowerCase(java.util.Locale.ROOT);
	}

	/** The rarity colour from the item list, otherwise the colour the game used in chat. */
	public int rarityColor() {
		return item != null ? item.rarityColor() : nameColor >= 0 ? nameColor : titleColor;
	}

	public int accentColor() {
		return deleted ? RED : item != null ? item.accentColor() : rarityColor();
	}

	public boolean isDye() {
		return !deleted && item != null && item.kind() == RngItem.Kind.DYE && item.color() >= 0;
	}
}
