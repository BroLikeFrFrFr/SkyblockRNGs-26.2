package com.brolikefrfr.skyblockrngs.client.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An ability with a cooldown, read from the description of an item. So every item works without a list.
 *
 * @param item     SkyBlock ID of the item
 * @param name     as written on the item, for example "Ice Bolt"
 * @param left     whether a left click uses it
 * @param right    whether a right click uses it
 * @param sneak    whether the player has to sneak
 * @param cooldown in milliseconds
 */
public record Ability(String item, String name, boolean left, boolean right, boolean sneak, long cooldown) {
	private static final Pattern NAME = Pattern.compile("^\\W*(?:\\w+ )?Ability: (?<name>.+?)(?:\\s+(?<how>(?:(?:SNEAK|HOLD|DOUBLE)\\s+)*(?:LEFT|RIGHT)(?:/(?:LEFT|RIGHT))? CLICK))?\\s*$");
	private static final Pattern COOLDOWN = Pattern.compile("^\\W*Cooldown: (?<amount>\\d+(?:\\.\\d+)?) ?(?<unit>s|m|h|hours?|minutes?|seconds?)\\b");
	/** Shorter ones are over before they can be read. */
	private static final long SHORTEST = 1000;
	private static final long LONGEST = 24 * 3_600_000L;

	/** @param lore the lines of the description without colours */
	public static List<Ability> read(String item, List<String> lore) {
		List<Ability> found = new ArrayList<>();
		String name = null;
		String how = "";

		for (String line : lore) {
			Matcher matcher = NAME.matcher(line);

			if (matcher.matches()) {
				name = matcher.group("name");
				how = matcher.group("how") == null ? "" : matcher.group("how");
				continue;
			}

			matcher = COOLDOWN.matcher(line);

			// Abilities without a click work by themselves, for example on armour.
			if (name != null && !how.isEmpty() && matcher.find()) {
				long unit = switch (matcher.group("unit").charAt(0)) {
					case 'h' -> 3_600_000;
					case 'm' -> 60_000;
					default -> 1000;
				};
				long time = Math.round(Double.parseDouble(matcher.group("amount")) * unit);

				if (time >= SHORTEST && time <= LONGEST) {
					found.add(new Ability(item, name, how.contains("LEFT"), how.contains("RIGHT"), how.contains("SNEAK"), time));
				}

				name = null;
			}
		}

		return List.copyOf(found);
	}

	String key() {
		return item + "/" + name;
	}
}
