package com.brolikefrfr.skyblockrngs.client.registry;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Where every listed drop comes from, with the base chance of each source. Slayer bosses have one entry for each tier. */
public final class Sources {
	private static final String PATH = "/assets/skyblockrngs/sources.json";
	private static final Pattern LEVEL = Pattern.compile("\\[Lv ?(?<level>\\d+)]");
	/** The health and everything after it, for example "1.2M/300M&#x2764;" or "45 Hits". */
	private static final Pattern HEALTH = Pattern.compile("\\s[\\d.,]+[kMBT]?(?:/[\\d.,]+[kMBT]?)?\\s*(?:\u2764|\u2665|Hits?\\b).*$");
	private static final Pattern EDGE = Pattern.compile("^[^\\p{L}]+|[^\\p{L})]+$");
	private static final Pattern VARIANT = Pattern.compile("^(?<variant>Corrupted|Runic) ");
	/** Mythological mobs have the griffin's rarity in their name. */
	private static final Pattern GRIFFIN = Pattern.compile("^(?:Blessed|Stalwart|Venerable|Exalted|Empyrean) ");
	/** Mobs with another name above them than in the list. */
	private static final Map<String, String> OTHER_NAMES = Map.of("Atoned Horror", "Revenant Horror V", "Frozen Lost Adventurer", "Frozen Adventurer", "Wetwing", "Wet Wing",
			"Siamese Lynxes", "Siamese Lynx");
	private static final Map<String, List<Source>> BY_ITEM = new LinkedHashMap<>();
	private static final Map<String, String> MOBS = new HashMap<>();

	/**
	 * A mob from the name above it.
	 *
	 * @param name  its name in the list. A Runic mob that is not in the list is called "Runic mob"
	 * @param level 0 when it is not shown
	 */
	public record Mob(String name, int level, boolean runic) {
	}

	static {
		try (InputStream in = Sources.class.getResourceAsStream(PATH)) {
			if (in == null) {
				throw new IOException("Missing " + PATH);
			}

			JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			json.entrySet().forEach(entry -> {
				List<Source> sources = new ArrayList<>();
				entry.getValue().getAsJsonArray().forEach(e -> sources.add(read(e.getAsJsonObject())));
				BY_ITEM.put(entry.getKey(), List.copyOf(sources));
			});
		} catch (IOException e) {
			throw new IllegalStateException("Could not read where drops come from", e);
		}

		List<String> names = BY_ITEM.values().stream().flatMap(List::stream).flatMap(s -> s.mobs().stream()).toList();
		names.forEach(name -> MOBS.put(name.toLowerCase(Locale.ROOT), name));
		names.forEach(name -> MOBS.putIfAbsent(plain(name).toLowerCase(Locale.ROOT), plain(name)));
		OTHER_NAMES.forEach((other, name) -> MOBS.put(other.toLowerCase(Locale.ROOT), name));
		names.stream().filter(name -> name.endsWith(" Dragon")).forEach(name -> MOBS.put(name.toLowerCase(Locale.ROOT).replace(" dragon", " ender dragon"), name));
	}

	private Sources() {
	}

	private static Source read(JsonObject json) {
		List<String> mobs = new ArrayList<>();
		List<Pattern> when = new ArrayList<>();

		if (json.has("mobs")) {
			json.getAsJsonArray("mobs").forEach(m -> mobs.add(m.getAsString()));
		}

		if (json.has("when")) {
			for (String part : json.get("when").getAsString().split("&")) {
				when.add(Pattern.compile("\\b(?:" + part.replace("/", "|") + ")\\b"));
			}
		}

		Source.Stat stat = json.has("stat") ? Stream.of(Source.Stat.values()).filter(s -> s.title.equals(json.get("stat").getAsString())).findFirst().orElseThrow()
				: mobs.isEmpty() ? Source.Stat.NONE : Source.Stat.MAGIC_FIND;
		return new Source(json.has("chance") ? json.get("chance").getAsDouble() : 0, List.copyOf(mobs), json.has("from") ? json.get("from").getAsString() : null,
				List.copyOf(when), json.has("runic") ? json.get("runic").getAsInt() : 0, stat);
	}

	private static String plain(String mob) {
		return GRIFFIN.matcher(mob).replaceFirst("");
	}

	/** IDs of the items that have an entry. */
	public static Collection<String> items() {
		return BY_ITEM.keySet();
	}

	/** @return every source, the best chance first; empty for items that are not listed */
	public static List<Source> of(RngItem item) {
		return item == null ? List.of() : BY_ITEM.getOrDefault(item.id(), List.of());
	}

	/** @return the best of the sources from these mobs, or null when none of them drops the item */
	public static Source from(RngItem item, Collection<Mob> mobs) {
		return of(item).stream().flatMap(source -> mobs.stream().filter(mob -> drops(source, mob)).map(mob -> source.of(mob.name)))
				.max(Comparator.comparingDouble(Source::chance)).orElse(null);
	}

	private static boolean drops(Source source, Mob mob) {
		if (source.runic() > 0) {
			return mob.runic && mob.level >= source.runic();
		}

		return source.mobs().contains(mob.name) || source.mobs().contains(plain(mob.name))
				|| plain(mob.name).equals(mob.name) && source.mobs().stream().anyMatch(name -> plain(name).equals(mob.name));
	}

	/**
	 * Finds the source from a drop message and the place, for example "BEDROCK CHEST REWARDS" and "M7".
	 *
	 * @param whole whether everything about the source has to be known, otherwise the best source that fits a part of it
	 */
	public static Source from(RngItem item, String text, boolean whole) {
		String upper = text.toUpperCase(Locale.ROOT);
		Source best = null;
		int most = 0;

		for (Source source : of(item)) {
			int known = (int) source.when().stream().filter(part -> part.matcher(upper).find()).count();

			// The best chance comes first, so an equal match never replaces it.
			if (known > most && (!whole || known == source.when().size())) {
				best = source;
				most = known;
			}
		}

		return best;
	}

	/**
	 * Finds the mob in the name shown above it, for example "[Lv144] Voidgloom Seraph IV 210M&#x2764;".
	 *
	 * @param purple whether the name is dark purple, like the names of Runic mobs
	 * @return null when it has no listed drop
	 */
	public static Mob mob(String tag, boolean purple) {
		String clean = tag.replaceAll("\u00A7.", "");
		Matcher health = HEALTH.matcher(clean);
		boolean alive = health.find();
		String name = alive ? health.replaceFirst("") : clean;
		Matcher level = LEVEL.matcher(name);
		int number = level.find() ? Integer.parseInt(level.group("level").substring(0, Math.min(6, level.group("level").length()))) : 0;
		name = EDGE.matcher(level.replaceAll("")).replaceAll("");
		Matcher variant = VARIANT.matcher(name);
		boolean special = variant.find();
		boolean runic = alive && (special ? variant.group("variant").equals("Runic") : purple);
		name = special ? variant.replaceFirst("") : name;
		String known = MOBS.get(name.toLowerCase(Locale.ROOT));
		known = known == null ? MOBS.get(plain(name).toLowerCase(Locale.ROOT)) : known;
		return known != null ? new Mob(known, number, runic) : runic ? new Mob("Runic mob", number, true) : null;
	}
}
