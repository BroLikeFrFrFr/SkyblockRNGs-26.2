package com.brolikefrfr.skyblockrngs.client.registry;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;

import net.minecraft.util.datafix.fixes.ItemStackTheFlatteningFix;

/**
 * What the SkyBlock items look like that are not in the drop list, for example most attribute shards. They can still be a
 * drop with a rare title, and then only their name is known.
 */
public final class Looks {
	private static final String PATH = "/assets/skyblockrngs/looks.tsv";
	/** Renamed again after Minecraft 1.13. */
	private static final Map<String, String> RENAMED = Map.of("minecraft:cactus_green", "minecraft:green_dye", "minecraft:rose_red", "minecraft:red_dye",
			"minecraft:dandelion_yellow", "minecraft:yellow_dye", "minecraft:sign", "minecraft:oak_sign", "minecraft:grass", "minecraft:short_grass");
	private static Map<String, RngItem> byName;

	private Looks() {
	}

	/** @return an item that is only good for its picture, or null when nothing is known about the name */
	public static RngItem find(String name) {
		String key = Registry.normalise(name);
		RngItem found = all().get(key);
		return found != null || !key.endsWith("s") ? found : all().get(key.substring(0, key.length() - 1));
	}

	public static List<String> names() {
		return all().values().stream().map(RngItem::name).toList();
	}

	static synchronized Map<String, RngItem> all() {
		if (byName == null) {
			byName = new HashMap<>();

			try (InputStream in = Looks.class.getResourceAsStream(PATH)) {
				if (in == null) {
					throw new IOException("Missing " + PATH);
				}

				new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().map(line -> line.split("\t", -1)).forEach(Looks::add);
			} catch (IOException | RuntimeException e) {
				SkyblockRNGs.LOGGER.error("Could not read what other items look like", e);
			}
		}

		return byName;
	}

	private static void add(String[] parts) {
		String key = Registry.normalise(parts[0]);
		String leather = part(parts, 4);
		byName.putIfAbsent(key, new RngItem("look:" + key, parts[0], "", List.of(), RngItem.Kind.ITEM, Tier.COMMON, RngItem.RarityClass.COMMON, null, null, 0, null,
				part(parts, 2), model(parts[1]), part(parts, 3), -1, leather == null ? -1 : Integer.parseInt(leather), part(parts, 5) != null, null, false));
	}

	private static String part(String[] parts, int index) {
		return index < parts.length && !parts[index].isEmpty() ? parts[index] : null;
	}

	/** Items from before Minecraft 1.13 have a number behind their name, for example "dye#4". */
	private static String model(String name) {
		int split = name.indexOf('#');
		String id = "minecraft:" + (split < 0 ? name : name.substring(0, split));
		String now = ItemStackTheFlatteningFix.updateItem(id, split < 0 ? 0 : Integer.parseInt(name.substring(split + 1)));
		return RENAMED.getOrDefault(now == null ? id : now, now == null ? id : now);
	}
}
