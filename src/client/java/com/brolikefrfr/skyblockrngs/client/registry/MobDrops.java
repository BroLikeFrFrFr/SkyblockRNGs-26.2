package com.brolikefrfr.skyblockrngs.client.registry;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Which listed drops every mob has, with the base chance in percent. Slayer bosses have one entry for each tier. */
public final class MobDrops {
	private static final String PATH = "/assets/skyblockrngs/mobs.json";
	private static final Pattern LEVEL = Pattern.compile("\\[Lv ?\\d+]");
	/** The health and everything after it, for example "1.2M/300M&#x2764;" or "45 Hits". */
	private static final Pattern HEALTH = Pattern.compile("\\s[\\d.,]+[kMBT]?(?:/[\\d.,]+[kMBT]?)?\\s*(?:\u2764|\u2665|Hits?\\b).*$");
	private static final Pattern EDGE = Pattern.compile("^[^\\p{L}]+|[^\\p{L})]+$");
	private static final Pattern VARIANT = Pattern.compile("^(?:Corrupted|Runic) ");
	private static final Map<String, Map<RngItem, Double>> MOBS = new LinkedHashMap<>();
	private static final Map<String, String> BY_NAME = new HashMap<>();

	static {
		try (InputStream in = MobDrops.class.getResourceAsStream(PATH)) {
			if (in == null) {
				throw new IOException("Missing " + PATH);
			}

			JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			json.entrySet().forEach(mob -> {
				Map<RngItem, Double> drops = new LinkedHashMap<>();
				mob.getValue().getAsJsonObject().entrySet().forEach(drop -> {
					RngItem item = Registry.find(drop.getKey());

					if (item == null) {
						throw new IllegalStateException("Unknown drop " + drop.getKey() + " of " + mob.getKey());
					}

					drops.put(item, drop.getValue().getAsDouble());
				});
				MOBS.put(mob.getKey(), Map.copyOf(drops));
				BY_NAME.put(mob.getKey().toLowerCase(Locale.ROOT), mob.getKey());
			});
		} catch (IOException e) {
			throw new IllegalStateException("Could not read the drops of mobs", e);
		}
	}

	private MobDrops() {
	}

	public static Map<String, Map<RngItem, Double>> all() {
		return MOBS;
	}

	/** @return base chances in percent, empty for a mob without a listed drop */
	public static Map<RngItem, Double> of(String mob) {
		return mob == null ? Map.of() : MOBS.getOrDefault(mob, Map.of());
	}

	/**
	 * Finds the mob in the name shown above it, for example "[Lv144] Voidgloom Seraph IV 210M&#x2764;".
	 *
	 * @return its name in the list, or null
	 */
	public static String byTag(String tag) {
		String name = HEALTH.matcher(tag.replaceAll("\u00A7.", "")).replaceFirst("");
		name = LEVEL.matcher(name).replaceAll("");
		name = VARIANT.matcher(EDGE.matcher(name).replaceAll("")).replaceFirst("");
		return BY_NAME.get(name.toLowerCase(Locale.ROOT));
	}
}
