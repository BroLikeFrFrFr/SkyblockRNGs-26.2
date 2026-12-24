package com.brolikefrfr.skyblockrngs.client.animation;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

/** Fills in text templates. Information that is not known is never made up: the whole line is left out. */
public final class Placeholders {
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");

	private Placeholders() {
	}

	/** @return the text, or null when something in it is not known */
	public static String fill(String template, Drop drop, String player) {
		Matcher matcher = PLACEHOLDER.matcher(template);
		StringBuilder result = new StringBuilder();

		while (matcher.find()) {
			String value = value(matcher.group(1).toLowerCase(Locale.ROOT), drop, player);

			if (value == null) {
				return null;
			}

			matcher.appendReplacement(result, Matcher.quoteReplacement(value));
		}

		String text = matcher.appendTail(result).toString().strip();
		return text.isEmpty() ? null : text;
	}

	private static String value(String key, Drop drop, String player) {
		boolean showUnknown = Config.get().settings.on(Settings.PRICE_UNKNOWN) && Config.get().settings.on(Settings.PRICES);
		return switch (key) {
			case "item" -> drop.quantity() > 1 ? drop.name() + " x" + String.format(Locale.ROOT, "%,d", drop.quantity()) : drop.name();
			case "item_id" -> drop.item() == null ? null : drop.item().skyblockId();
			case "rarity" -> drop.item() == null ? null : drop.item().tier().title();
			case "drop" -> drop.title();
			case "category" -> drop.item() == null ? null : drop.item().category().name();
			case "price", "price_full" -> {
				if (drop.deleted()) {
					yield null;
				}

				Double price = Prices.INSTANCE.total(drop);
				yield price == null ? showUnknown ? "Unknown" : null : Prices.format(price, key.equals("price_full") || Config.get().settings.on(Settings.PRICE_FULL));
			}
			case "quantity" -> String.valueOf(drop.quantity());
			case "magic_find" -> drop.magicFind();
			case "chance" -> drop.chance() <= 0 ? null : RngItem.percent(drop.chance());
			case "odds" -> drop.chance() <= 0 ? null : RngItem.odds(drop.chance());
			case "player" -> player;
			case "source" -> drop.item() == null ? null : drop.item().category().name();
			case "lootshare" -> drop.lootshare() ? drop.helped() == null ? "Loot share" : "Loot share with " + drop.helped() : null;
			case "meter" -> drop.meter() ? "RNG Meter" : null;
			case "dye" -> drop.isDye() ? drop.name() : null;
			case "time" -> LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
			case "date" -> LocalDate.now().toString();
			case "total_drops" -> String.valueOf(History.INSTANCE.totalDrops());
			case "item_count" -> String.valueOf(History.INSTANCE.count(drop.key()));
			default -> null;
		};
	}
}
