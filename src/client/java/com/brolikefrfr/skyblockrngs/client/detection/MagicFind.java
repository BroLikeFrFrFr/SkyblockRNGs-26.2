package com.brolikefrfr.skyblockrngs.client.detection;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

/** Reads the Magic Find in a drop message, and what it does to a chance. */
final class MagicFind {
	private static final Pattern NUMBER = Pattern.compile("[\\d,]+(?:\\.\\d+)?");

	private MagicFind() {
	}

	/** @return the number in a text such as "208%", or -1 */
	static double parse(String text) {
		Matcher matcher = NUMBER.matcher(text == null ? "" : text);

		try {
			return matcher.find() ? Double.parseDouble(matcher.group().replace(",", "")) : -1;
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	/** Every point adds one percent of the base chance. The Dung Dye is the only listed drop of a mob that uses another stat. */
	static double chance(RngItem item, double base, double magicFind) {
		return Math.min(100, item != null && item.id().equals("dung_dye") ? base : base * (1 + Math.max(0, magicFind) / 100));
	}
}
