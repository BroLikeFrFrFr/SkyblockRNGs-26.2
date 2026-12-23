package com.brolikefrfr.skyblockrngs.client.registry;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.List;
import java.util.Locale;

/**
 * One supported drop.
 *
 * @param skyblockId SkyBlock ID; pets are {@code TYPE;tier}, books {@code ENCHANT;level} and runes {@code TYPE_RUNE;level}
 * @param rarityClass how exciting the drop is: ultra, rare or common
 * @param chance     best base drop chance in percent, or 0 when there is none
 * @param note       why there is no chance, for example "Crafted", or null
 * @param skin       texture hash on Mojang's texture server for heads, or null
 * @param model      vanilla item used as the base
 * @param packModel  item model in Hypixel's own resource pack, or null
 * @param color      dye colour, or the name colour of ultimate books; -1 when there is none
 * @param leather    leather armour colour or -1
 * @param byDefault  true when it plays although it is cheaper than the minimum value, false when it is off until the player turns it on, or null
 * @param afterMenu  whether its reveal waits until the open menu is closed
 */
public record RngItem(String id, String name, String skyblockId, List<String> aliases, Kind kind, Tier tier, RarityClass rarityClass,
		Category category, String source, double chance, String note, String skin, String model, String packModel, int color, int leather, boolean glint,
		Boolean byDefault, boolean afterMenu) {
	public enum Kind { ITEM, PET, BOOK, RUNE, DYE }

	public enum RarityClass { COMMON, RARE, ULTRA }

	/** For example "0.02% (1 in 5,000)", or the reason why there is no chance. */
	public String chanceText() {
		if (chance <= 0) {
			return note == null ? "Chance not published" : note;
		}

		return chance >= 20 ? percent(chance) : percent(chance) + " (" + odds(chance) + ")";
	}

	/** For example "0.0225%". */
	public static String percent(double chance) {
		return new BigDecimal(chance).round(new MathContext(3)).stripTrailingZeros().toPlainString() + "%";
	}

	/** For example "1 in 4,440". */
	public static String odds(double chance) {
		double tries = new BigDecimal(100 / chance).round(new MathContext(3)).doubleValue();
		return "1 in " + (tries < 20 && tries != Math.rint(tries) ? String.format(Locale.ROOT, "%.1f", tries) : String.format(Locale.ROOT, "%,.0f", tries));
	}

	/** The same pet in a rarity that has no entry of its own. Its settings stay shared, because the ID does not change. */
	public RngItem withTier(Tier other) {
		return other == tier ? this : new RngItem(id, name, skyblockId.replaceFirst(";\\d+$", ";" + other.ordinal()), aliases, kind, other, rarityClass, category,
				source, chance, note, skin, model, packModel, color, leather, glint, byDefault, afterMenu);
	}

	/** Common and guaranteed items are only recognised in messages. They are in no list and never play an animation. */
	public boolean listed() {
		return rarityClass != RarityClass.COMMON;
	}

	/** Dyes that are only sold in shops. They are listed so they can be previewed, but they are not RNG drops. */
	public boolean shopOnly() {
		return kind == Kind.DYE && "Shop item".equals(note);
	}

	/** The rarity colour shown in game. Ultimate enchantments have a pink name although the book itself is common. */
	public int rarityColor() {
		return kind == Kind.BOOK && color >= 0 ? color : tier.color;
	}

	/** The colour for effects: the dye colour for dyes, the rarity colour for everything else. */
	public int accentColor() {
		return kind == Kind.DYE && color >= 0 ? color : rarityColor();
	}
}
