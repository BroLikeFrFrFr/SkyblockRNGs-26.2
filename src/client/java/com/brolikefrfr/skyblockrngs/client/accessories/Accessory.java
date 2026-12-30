package com.brolikefrfr.skyblockrngs.client.accessories;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.Tier;

/**
 * One accessory of SkyBlock, from the list that tools/generate-accessories.ps1 makes.
 *
 * @param line  the ID of the first accessory of its upgrade line; only the best one of a line gives Magical Power
 * @param place how many lower ones there are in that line
 * @param never not suggested, because it was removed or only works in the Rift
 * @param fixed cannot be recombobulated
 * @param forge made in the Forge, which removes the Recombobulator of the lower one
 * @param soulbound cannot be traded, so nobody sells it
 * @param cost  what it is made of or sold for by an NPC, by SkyBlock ID or "coins"; empty when that is not known
 * @param stage from 0 for new players to 7
 * @param how   where to get it, in words
 */
public record Accessory(String id, String name, Tier tier, String line, int place, boolean never, boolean fixed, boolean forge, boolean soulbound, Map<String, Long> cost, int stage,
		String how) {
	public static final String HEGEMONY = "HEGEMONY_ARTIFACT";
	private static final String PATH = "/assets/skyblockrngs/accessories.tsv";
	private static Map<String, Accessory> byId;
	private static Map<String, Accessory> byName;

	/** Magical Power of a rarity. Special accessories give none since SkyBlock 0.27.3. */
	public static int power(Tier tier) {
		return switch (tier) {
			case COMMON -> 3;
			case UNCOMMON -> 5;
			case RARE -> 8;
			case EPIC -> 12;
			case LEGENDARY -> 16;
			case MYTHIC -> 22;
			case DIVINE -> 28;
			default -> 0;
		};
	}

	/** The rarity after a Recombobulator 3000. */
	public static Tier raised(Tier tier) {
		return tier == Tier.VERY_SPECIAL || tier == Tier.ULTIMATE ? tier : Tier.values()[tier.ordinal() + 1];
	}

	/** Power that an accessory gives in this rarity. */
	public static int power(String id, Tier tier) {
		return power(tier) * (id.equals(HEGEMONY) ? 2 : 1);
	}

	public static Accessory byId(String id) {
		return all().get(id);
	}

	public static Accessory byName(String name) {
		all();
		return byName.get(Registry.normalise(name));
	}

	/** The line of an item. Items that are not in the list are a line of their own. */
	public static String line(String id) {
		Accessory known = byId(id);
		return known == null ? id : known.line;
	}

	/** All upgrade lines, each from its lowest to its best accessory. */
	public static Map<String, List<Accessory>> lines() {
		Map<String, List<Accessory>> lines = new LinkedHashMap<>();
		all().values().forEach(a -> lines.computeIfAbsent(a.line, l -> new ArrayList<>()).add(a));
		return lines;
	}

	public static synchronized Map<String, Accessory> all() {
		if (byId == null) {
			Map<String, Accessory> ids = new LinkedHashMap<>();
			Map<String, Accessory> names = new LinkedHashMap<>();

			try (InputStream in = Accessory.class.getResourceAsStream(PATH)) {
				if (in == null) {
					throw new IOException("Missing " + PATH);
				}

				new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().map(Accessory::read).forEach(a -> {
					ids.put(a.id, a);
					names.putIfAbsent(Registry.normalise(a.name), a);
				});
			} catch (IOException | RuntimeException e) {
				SkyblockRNGs.LOGGER.error("Could not read the accessories", e);
			}

			byName = names;
			byId = ids;
		}

		return byId;
	}

	private static Accessory read(String text) {
		String[] parts = text.split("\t", -1);
		Map<String, Long> cost = new LinkedHashMap<>();

		if (!parts[6].isEmpty()) {
			for (String part : parts[6].split(",")) {
				int split = part.lastIndexOf('*');
				cost.put(part.substring(0, split), Long.parseLong(part.substring(split + 1)));
			}
		}

		// The only accessory above Mythic is called Supreme in the data of the game.
		Tier tier = parts[2].equals("SUPREME") ? Tier.DIVINE : Tier.valueOf(parts[2]);
		return new Accessory(parts[0], parts[1], tier, parts[3], Integer.parseInt(parts[4]), parts[5].contains("x"), parts[5].contains("n"), parts[5].contains("f"),
				parts[5].contains("s"), Map.copyOf(cost), Integer.parseInt(parts[7]), parts[8]);
	}
}
