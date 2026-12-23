package com.brolikefrfr.skyblockrngs.client.animation.presets;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.TextOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.util.JsonFiles;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Built-in presets, which always exist, and the player's own presets, one file each. */
public final class Presets {
	public static final String DEFAULT = "Classic";
	private static final int VERSION = 1;
	private static final int MAX_BYTES = 256 * 1024;
	private static final String SHARE_PREFIX = "SRNG1:";
	private static final Map<String, Values> BUILT_IN = new LinkedHashMap<>();
	private static final Map<String, Values> CUSTOM = new LinkedHashMap<>();
	private static Path folder;

	static {
		// Every preset takes its colours from the rarity of the item.
		BUILT_IN.put(DEFAULT, new Values(StyleOptions.SET));

		Values minimal = builtIn("Minimal");
		set(minimal, StyleOptions.ITEM_SIZE, 72, StyleOptions.ROT_Y, -180, StyleOptions.SCALE_OVER, 1.05, StyleOptions.BOUNCE, 0, StyleOptions.RAYS, false,
				StyleOptions.RING, false, StyleOptions.PARTICLES, false, StyleOptions.GLOW_INTENSITY, 0.45, StyleOptions.DISPLAY, 1100,
				StyleOptions.SOUND_ID, "minecraft:entity.experience_orb.pickup", StyleOptions.TILT, 2, StyleOptions.SWAY, 8);
		text(minimal, "rarity", false, 0, 0);
		text(minimal, "name", true, 56, 1.8);
		text(minimal, "magic_find", false, 0, 0);
		text(minimal, "chance", true, 72, 0.9);

		Values legendary = builtIn("Legendary");
		set(legendary, StyleOptions.PARTICLE_STYLE, "Stars", StyleOptions.PARTICLE_COUNT, 60, StyleOptions.SCALE_OVER, 1.32,
				StyleOptions.BOUNCE, 0.09, StyleOptions.ITEM_SIZE, 135, StyleOptions.GLOW_INTENSITY, 0.95, StyleOptions.RAY_OPACITY, 0.45,
				StyleOptions.DISPLAY, 1900, StyleOptions.SOUND_ID, "minecraft:entity.firework_rocket.large_blast");

		Values mythic = builtIn("Mythic");
		set(mythic, StyleOptions.GLOW_RADIUS, 2.3, StyleOptions.PARTICLE_STYLE, "Magical dust", StyleOptions.PARTICLE_COUNT, 60,
				StyleOptions.PARTICLE_AMBIENT, 24, StyleOptions.PARTICLE_GRAVITY, -20, StyleOptions.DISPLAY, 1900,
				StyleOptions.SOUND_ID, "minecraft:block.amethyst_block.chime");

		Values cinematic = builtIn("Cinematic");
		set(cinematic, StyleOptions.APPEAR, 900, StyleOptions.IMPACT, 700, StyleOptions.DISPLAY, 3000, StyleOptions.DISAPPEAR, 1100,
				StyleOptions.SOUND_AT, 850, StyleOptions.PARTICLES_AT, 850, StyleOptions.TEXT_AT, 1200, StyleOptions.ROT_Y, -720, StyleOptions.ITEM_SIZE, 145,
				StyleOptions.SCALE_OVER, 1.08, StyleOptions.BOUNCE, 0.02, StyleOptions.EASE_APPEAR, "Quintic out", StyleOptions.BACKGROUND, "Vignette",
				StyleOptions.PARTICLE_LIFE, 2400, StyleOptions.PARTICLE_SPEED, 90, StyleOptions.PARTICLE_GRAVITY, 0, StyleOptions.PARTICLE_STYLE, "Soft light");

		Values compact = builtIn("Compact");
		set(compact, StyleOptions.POS_X, 0.36, StyleOptions.POS_Y, -0.32, StyleOptions.GROUP_SCALE, 0.5, StyleOptions.RAYS, false,
				StyleOptions.PARTICLE_COUNT, 16, StyleOptions.PARTICLE_AMBIENT, 6, StyleOptions.ENTER_FROM, "Right");
		text(compact, "name", true, 86, 2.4);

		Values dye = builtIn("Dye");
		TextOptions dyeName = StyleOptions.text("name");
		set(dye, StyleOptions.GLOW_SOURCE, "Dye", StyleOptions.PARTICLE_SOURCE, "Dye", StyleOptions.PARTICLE_STYLE, "Circular burst",
				StyleOptions.PARTICLE_COUNT, 60, StyleOptions.PARTICLE_AMBIENT, 22, StyleOptions.GLOW_RADIUS, 2.4, StyleOptions.DISPLAY, 2000,
				dyeName.colorMode, "Dye gradient", dyeName.colorSpeed, 0.4);
	}

	private Presets() {
	}

	private static Values builtIn(String name) {
		Values values = new Values(StyleOptions.SET);
		BUILT_IN.put(name, values);
		return values;
	}

	private static void set(Values values, Object... pairs) {
		for (int i = 0; i < pairs.length; i += 2) {
			values.set((Option) pairs[i], pairs[i + 1]);
		}
	}

	private static void text(Values values, String key, boolean on, double y, double size) {
		TextOptions text = StyleOptions.text(key);
		values.set(text.enabled, on);

		if (on) {
			values.set(text.y, y).set(text.size, size);
		}
	}

	public static List<String> names() {
		List<String> names = new ArrayList<>(BUILT_IN.keySet());
		names.addAll(CUSTOM.keySet());
		return names;
	}

	public static boolean isBuiltIn(String name) {
		return BUILT_IN.containsKey(name);
	}

	/** Finds a preset by name, ignoring case. Built-in presets come first. @return its exact name or null */
	public static String get(String name) {
		return names().stream().filter(n -> n.equalsIgnoreCase(name)).findFirst().orElse(null);
	}

	/** Values of a preset, or the defaults when it does not exist. They must not be changed. */
	public static Values values(String name) {
		Values values = BUILT_IN.get(name);

		if (values == null) {
			values = CUSTOM.get(name);
		}

		return values != null ? values : BUILT_IN.get(DEFAULT);
	}

	public static void load(Path presetFolder) {
		folder = presetFolder;
		CUSTOM.clear();

		if (!Files.isDirectory(folder)) {
			return;
		}

		try (Stream<Path> files = Files.list(folder)) {
			for (Path file : files.filter(p -> p.toString().endsWith(".json")).sorted().toList()) {
				JsonObject json = Files.size(file) > MAX_BYTES ? null : JsonFiles.read(file);
				String error = json == null ? "the file is damaged" : add(json, true);

				if (error != null) {
					SkyblockRNGs.LOGGER.warn("Skipped preset {}: {}", file.getFileName(), error);
				}
			}
		} catch (IOException e) {
			SkyblockRNGs.LOGGER.warn("Could not list presets", e);
		}
	}

	/** Saves a copy of {@code values} under {@code name}. @return an error message, or null when it worked */
	public static String save(String name, Values values) {
		String clean = clean(name);

		if (clean.isEmpty()) {
			return "Enter a name with letters or numbers.";
		}

		if (get(clean) != null && isBuiltIn(get(clean))) {
			return "Built-in presets cannot be replaced.";
		}

		String existing = get(clean);

		if (existing != null) {
			CUSTOM.remove(existing);
		}

		CUSTOM.put(clean, values.flatten());
		return folder != null && !JsonFiles.write(file(clean), toJson(clean)) ? "The file could not be saved." : null;
	}

	public static boolean delete(String name) {
		if (CUSTOM.remove(name) == null) {
			return false;
		}

		try {
			if (folder != null) {
				Files.deleteIfExists(file(name));
			}
		} catch (IOException e) {
			SkyblockRNGs.LOGGER.warn("Could not delete preset {}", name, e);
		}

		return true;
	}

	/** @return an error message, or null when it worked */
	public static String rename(String from, String to) {
		String clean = clean(to);

		if (!CUSTOM.containsKey(from)) {
			return "Built-in presets cannot be renamed.";
		}

		if (get(clean) != null) {
			return "That name is already used.";
		}

		Values values = CUSTOM.get(from);
		String error = save(clean, values);

		if (error == null) {
			delete(from);
		}

		return error;
	}

	/** A free name based on {@code name}, for example "Classic 2". */
	public static String freeName(String name) {
		String base = clean(name).replaceFirst(" \\d+$", "");
		int number = 2;

		while (get(base + " " + number) != null) {
			number++;
		}

		return base + " " + number;
	}

	private static JsonObject toJson(String name) {
		JsonObject json = new JsonObject();
		json.addProperty("version", VERSION);
		json.addProperty("name", name);
		json.add("style", values(name).toJson());
		return json;
	}

	/** Only the name and known, checked style values are read. Anything else in the data is ignored. */
	private static String add(JsonObject json, boolean replace) {
		if (!json.has("name") || !json.get("name").isJsonPrimitive() || !json.has("style") || !json.get("style").isJsonObject()) {
			return "this is not a SkyblockRNGs preset";
		}

		if (json.has("version") && (!json.get("version").isJsonPrimitive() || !json.get("version").getAsString().equals("" + VERSION))) {
			return "it was made with a different version";
		}

		String name = clean(json.get("name").getAsString());

		if (name.isEmpty()) {
			return "it has no name";
		}

		String existing = get(name);

		if (existing != null && (!replace || isBuiltIn(existing))) {
			name = freeName(name);
		}

		CUSTOM.put(name, new Values(StyleOptions.SET).read(json.getAsJsonObject("style")));
		lastImported = name;
		return null;
	}

	private static String lastImported;

	/** Name of the preset added by the last successful import. */
	public static String lastImported() {
		return lastImported;
	}

	/** Text that can be pasted to a friend. It holds only the name and the style. */
	public static String share(String name) {
		try {
			ByteArrayOutputStream bytes = new ByteArrayOutputStream();

			try (GZIPOutputStream zip = new GZIPOutputStream(bytes)) {
				zip.write(toJson(name).toString().getBytes(StandardCharsets.UTF_8));
			}

			return SHARE_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	/** Reads a share code or preset JSON. @return an error message, or null when it worked */
	public static String importText(String text) {
		String trimmed = text == null ? "" : text.strip();

		if (trimmed.isEmpty() || trimmed.length() > MAX_BYTES) {
			return "The clipboard does not hold a preset.";
		}

		try {
			String json = trimmed;

			if (trimmed.startsWith(SHARE_PREFIX)) {
				byte[] packed = Base64.getUrlDecoder().decode(trimmed.substring(SHARE_PREFIX.length()));

				try (GZIPInputStream zip = new GZIPInputStream(new ByteArrayInputStream(packed))) {
					byte[] raw = zip.readNBytes(MAX_BYTES + 1);

					if (raw.length > MAX_BYTES) {
						return "The preset is too large.";
					}

					json = new String(raw, StandardCharsets.UTF_8);
				}
			}

			String error = add(JsonParser.parseString(json).getAsJsonObject(), false);

			if (error != null) {
				return "Not imported: " + error + ".";
			}

			return folder != null && !JsonFiles.write(file(lastImported), toJson(lastImported)) ? "The file could not be saved." : null;
		} catch (IOException | RuntimeException e) {
			return "The clipboard does not hold a valid preset.";
		}
	}

	private static String clean(String name) {
		String clean = name.replaceAll("[^\\p{L}\\p{N} _-]", "").replaceAll("\\s+", " ").strip();
		return clean.substring(0, Math.min(32, clean.length())).strip();
	}

	/** Names are reduced to safe characters, so a preset can never write outside its folder. */
	private static Path file(String name) {
		String safe = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
		return folder.resolve(safe + "-" + Integer.toHexString(name.hashCode()) + ".json");
	}
}
