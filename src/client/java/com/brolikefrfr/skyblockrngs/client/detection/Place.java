package com.brolikefrfr.skyblockrngs.client.detection;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.client.Minecraft;

/**
 * Which dungeon floor or Kuudra tier the player is in, and how many Summoning Eyes they placed. Read from the sidebar, the
 * title of the reward menu and chat, which the game shows anyway.
 */
final class Place {
	static final Place INSTANCE = new Place();
	/** "The Catacombs (M7)" or "Kuudra's Hollow (T5)". */
	private static final Pattern SIDEBAR = Pattern.compile("\\((?<place>[FMT][1-7])\\)");
	private static final Pattern FLOOR_MENU = Pattern.compile("(?<master>Master )?(?:Mode )?(?:The )?Catacombs - Fl\\w* (?<floor>[IV]+)\\b");
	private static final Pattern KUUDRA_MENU = Pattern.compile("Kuudra - (?<tier>Basic|Hot|Burning|Fiery|Infernal)");
	private static final Pattern EYE = Pattern.compile("^\\W*You (?<how>placed|recovered) a Summoning Eye!");
	private static final Pattern DRAGON = Pattern.compile("^\\s*[A-Z]+ DRAGON DOWN!\\s*$");
	private static final List<String> FLOORS = List.of("I", "II", "III", "IV", "V", "VI", "VII");
	private static final List<String> TIERS = List.of("Basic", "Hot", "Burning", "Fiery", "Infernal");
	private static final int EYES = 8;
	/** How long the last reward menu counts. */
	private static final long MENU_TIME = 60_000;

	private String menu = "";
	private long menuUntil;
	private int eyes;
	private boolean used;

	void reset() {
		menu = "";
		eyes = 0;
		used = false;
	}

	void tick(Minecraft client, long now) {
		String found = client.gui.screen() == null ? "" : menu(client.gui.screen().getTitle().getString().replaceAll("\u00A7.", ""));

		if (!found.isEmpty()) {
			menu = found;
			menuUntil = now + MENU_TIME;
		}
	}

	void read(String message) {
		Matcher eye = EYE.matcher(message);

		if (eye.find()) {
			eyes = Math.max(0, Math.min(EYES, (used ? 0 : eyes) + (eye.group("how").equals("placed") ? 1 : -1)));
			used = false;
		} else if (DRAGON.matcher(message).matches()) {
			// The eyes still count until its loot is picked up.
			used = true;
		}
	}

	/** For example "M7" or "T5 4 EYES". */
	String text(Minecraft client, long now) {
		String place = client.level == null ? "" : sidebar(SkyBlock.sidebar(client));
		place = place.isEmpty() && now <= menuUntil ? menu : place;
		return eyes == 0 ? place : place + " " + eyes + " EYES";
	}

	static String sidebar(List<String> lines) {
		return lines.stream().map(SIDEBAR::matcher).filter(Matcher::find).map(m -> m.group("place")).findFirst().orElse("");
	}

	static String menu(String title) {
		Matcher floor = FLOOR_MENU.matcher(title);

		if (floor.find()) {
			int number = FLOORS.indexOf(floor.group("floor")) + 1;
			return number == 0 ? "" : (floor.group("master") == null ? "F" : "M") + number;
		}

		Matcher tier = KUUDRA_MENU.matcher(title);
		return tier.find() ? "T" + (TIERS.indexOf(tier.group("tier")) + 1) : "";
	}
}
