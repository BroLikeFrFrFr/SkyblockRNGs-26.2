package com.brolikefrfr.skyblockrngs.client.detection;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.ItemRule;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem.Kind;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem.RarityClass;

/** Decides which drops get a reveal. */
public final class DropFilter {
	/** The reason for drops that only miss the minimum value. They play no animation, but are still in the history. */
	public static final String CHEAP = "below the minimum value";
	private DropFilter() {
	}

	/**
	 * @param price price in coins, or null when it is not known; then only ultra rare drops pass the minimum value
	 * @return why the drop is hidden, or null when it is shown
	 */
	public static String reject(Drop drop, Config config, Double price) {
		Values s = config.settings;
		RngItem item = drop.item();
		ItemRule rule = config.ruleOrNull(item);

		if (!s.on(Settings.ENABLED)) {
			return "the mod is turned off";
		}

		if (drop.deleted() && !drop.test() && !s.on(Settings.HELMET_DELETED)) {
			return "deleted by the helmet";
		}

		if (item != null && !item.listed()) {
			return "a common item";
		}

		if (rule != null && rule.enabled != null) {
			return !rule.enabled ? "you turned this item off" : rule.minValue > 0 && price != null && price < rule.minValue ? "below the item's minimum value" : null;
		}

		if (rule != null && rule.favourite && s.on(Settings.ALWAYS_FAVOURITES)) {
			return null;
		}

		if (off(item, s)) {
			return "off by default";
		}

		boolean dye = item != null && item.kind() == Kind.DYE && !item.shopOnly() && s.on(Settings.ALWAYS_DYES);
		String reason = dye ? null : rules(drop, s, price);
		return reason != null ? reason : cheap(item, rule, s, price) ? CHEAP : null;
	}

	private static String rules(Drop drop, Values s, Double price) {
		String reason = drop.item() == null ? unlisted(drop, s) : listed(drop.item(), s);
		if (reason != null) {
			return reason;
		}

		if (drop.lootshare() && !s.on(Settings.LOOTSHARE)) {
			return "loot share drops are turned off";
		} else if (drop.meter() && !s.on(Settings.METER)) {
			return "RNG Meter drops are turned off";
		} else if (drop.origin() == Drop.Origin.CHEST && !s.on(Settings.CHESTS)) {
			return "chest rewards are turned off";
		} else if (drop.quantity() > 1 && !s.on(Settings.STACKS)) {
			return "stacked rewards are turned off";
		}

		int least = Settings.MIN_CLASS.choices.indexOf(s.str(Settings.MIN_CLASS)) - 1;

		if (drop.dropClass() != null && drop.dropClass().ordinal() < least) {
			return "below the minimum drop title";
		}

		if (price != null) {
			double most = (Double) s.get(Settings.MAX_VALUE);

			if (most > 0 && price > most) {
				return "above the maximum value";
			}
		}

		return null;
	}

	/** Whether a normal drop of this item is shown with the current settings. */
	public static boolean enabled(RngItem item, Config config) {
		ItemRule rule = config.ruleOrNull(item);

		if (!item.listed()) {
			return false;
		}

		if (rule != null && rule.enabled != null) {
			return rule.enabled;
		}

		if (rule != null && rule.favourite && config.settings.on(Settings.ALWAYS_FAVOURITES)) {
			return true;
		}

		return !off(item, config.settings) && !cheap(item, rule, config.settings, Prices.INSTANCE.worth(item))
				&& (item.kind() == Kind.DYE && !item.shopOnly() && config.settings.on(Settings.ALWAYS_DYES) || listed(item, config.settings) == null);
	}

	/** Items that stay off until the player turns them on, or asks for everything. */
	private static boolean off(RngItem item, Values s) {
		return item != null && Boolean.FALSE.equals(item.byDefault()) && !s.str(Settings.MODE).equals("ALL SUPPORTED");
	}

	/**
	 * Without a price only the most wanted drops count as valuable. Items that are not listed have their own rule. The
	 * minimum value for all drops does not count for items that are on by default, but one for the item itself does.
	 */
	private static boolean cheap(RngItem item, ItemRule rule, Values s, Double price) {
		double least = item != null && Boolean.TRUE.equals(item.byDefault()) ? 0 : (Double) s.get(Settings.MIN_VALUE);
		return price != null ? price < Math.max(least, rule == null ? 0 : rule.minValue) : least > 0 && item != null && item.rarityClass() != RarityClass.ULTRA;
	}

	/** Whether a drop gets the shorter reveal, because it is cheap. */
	public static boolean quick(Drop drop, Values s, Double price) {
		RarityClass rarity = drop.item() == null ? RarityClass.RARE : drop.item().rarityClass();
		return price != null ? price < (Double) s.get(Settings.QUICK_BELOW) : rarity != RarityClass.ULTRA;
	}

	private static String listed(RngItem item, Values s) {
		Option category = Settings.SET.byId("filter.category." + item.category().id());

		if (!s.on(category)) {
			return "its category is turned off";
		} else if (item.kind() == Kind.PET && !s.on(Settings.PETS)) {
			return "pets are turned off";
		} else if (item.kind() == Kind.BOOK && !s.on(Settings.BOOKS)) {
			return "books are turned off";
		}

		return switch (s.str(Settings.MODE)) {
			case "ULTRA RARE ONLY" -> item.rarityClass() == RarityClass.ULTRA ? null : "not an ultra rare drop";
			case "RARE RNG DROPS" -> !item.shopOnly() ? null : "sold in a shop";
			default -> null;
		};
	}

	private static String unlisted(Drop drop, Values s) {
		DropClass least = s.str(Settings.MODE).equals("ULTRA RARE ONLY") ? DropClass.INSANE : DropClass.CRAZY_RARE;
		return s.on(Settings.UNLISTED) && drop.dropClass() != null && drop.dropClass().compareTo(least) >= 0 ? null : "not in the item list";
	}

	/** Whether the message of an own drop is hidden from chat. Unknown items stay visible, unless they played an animation. */
	public static boolean hidesMessage(Reward reward, boolean played, Values settings) {
		return switch (settings.str(Settings.CHAT)) {
			case "Hide all" -> played || reward.isUnnamedBook() || reward.item() != null;
			case "Hide animated" -> played;
			default -> false;
		};
	}
}
