package com.brolikefrfr.skyblockrngs.client.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * The dyes that Vincent picks every SkyBlock year. His choice only depends on the year, so it can be worked out for every
 * year. It holds as long as Hypixel does not add a dye or change how he picks.
 */
public final class Vincent {
	/** He picked in another way before this year. */
	public static final int FIRST_YEAR = 489;
	public static final int LAST_YEAR = 9999;
	/** The order matters. Brass Dye was called Copper Dye before. */
	private static final List<String> DYES = List.of("Celeste", "Periwinkle", "Holly", "Brick Red", "Secret", "Sangria", "Celadon", "Pearlescent", "Midnight", "Necron", "Matcha",
			"Archfiend", "Bone", "Pelt", "Nadeshiko", "Frostbitten", "Iceberg", "Brass", "Dark Purple", "Treasure", "Flame", "Fossil", "Nyanza", "Wild Strawberry", "Livid",
			"Emerald", "Mythological", "Mocha", "Byzantium", "Jade", "Aquamarine", "Tentacle", "Cyclamen", "Dung", "Mango", "Carmine");
	/** When the first SkyBlock year began, and how long each one takes, in milliseconds. */
	private static final long START = 1_560_275_700_000L;
	private static final long YEAR = 446_400_000L;

	/** @param doubled the two dyes with twice the chance */
	public record Picks(RngItem doubled, RngItem alsoDoubled, RngItem tripled) {
	}

	private Vincent() {
	}

	public static Picks picks(int year) {
		int index = year - 1;
		List<String> pool = new ArrayList<>();

		for (int i = index % 2; i < DYES.size(); i += 2) {
			pool.add(DYES.get(i));
		}

		Collections.shuffle(pool, new Random(index));
		return new Picks(dye(pool.get(0)), dye(pool.get(2)), dye(pool.get(1)));
	}

	private static RngItem dye(String name) {
		return Registry.byName(name + " Dye", -1, false);
	}

	public static int year(long time) {
		return (int) Math.floorDiv(time - START, YEAR) + 1;
	}

	/** When a SkyBlock year begins, in milliseconds. */
	public static long begins(int year) {
		return START + (year - 1) * YEAR;
	}
}
