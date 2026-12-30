package com.brolikefrfr.skyblockrngs.client.registry;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** All supported drops, read from the bundled JSON files. */
public final class Registry {
	private static final Map<String, RngItem> BY_ID = new LinkedHashMap<>();
	private static final Map<String, RngItem> BY_ALIAS = new HashMap<>();
	private static final Map<String, RngItem> BY_SKYBLOCK_ID = new HashMap<>();
	private static final Map<String, List<RngItem>> BY_NAME = new HashMap<>();

	private static final List<RngItem> LISTED;

	static {
		Category.ALL.forEach(Registry::load);
		LISTED = BY_ID.values().stream().filter(RngItem::listed).toList();
	}

	private Registry() {
	}

	private static void load(Category category) {
		String path = "/assets/skyblockrngs/registry/" + category.id() + ".json";

		try (InputStream in = Registry.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IOException("Missing " + path);
			}

			for (JsonElement element : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
				add(read(category, element.getAsJsonObject()));
			}
		} catch (IOException e) {
			throw new IllegalStateException("Could not read the drop list " + category.id(), e);
		}
	}

	private static RngItem read(Category category, JsonObject json) {
		List<String> aliases = new ArrayList<>();

		if (json.has("aliases")) {
			JsonElement list = json.get("aliases");

			if (list.isJsonArray()) {
				list.getAsJsonArray().forEach(a -> aliases.add(a.getAsString()));
			} else {
				aliases.add(list.getAsString());
			}
		}

		return new RngItem(string(json, "id"), string(json, "name"), string(json, "skyblockId"), List.copyOf(aliases),
				RngItem.Kind.valueOf(string(json, "kind").toUpperCase(Locale.ROOT)), Tier.valueOf(string(json, "tier")),
				RngItem.RarityClass.valueOf(string(json, "class").toUpperCase(Locale.ROOT)), category, string(json, "source"),
				json.has("chance") ? json.get("chance").getAsDouble() : 0, string(json, "note"), string(json, "skin"), string(json, "model"), string(json, "packModel"),
				json.has("color") ? Integer.parseInt(string(json, "color"), 16) : -1,
				json.has("leather") ? json.get("leather").getAsInt() : -1, json.has("glint"),
				json.has("default") ? json.get("default").getAsBoolean() : null, json.has("afterMenu"));
	}

	private static String string(JsonObject json, String key) {
		return json.has(key) ? json.get(key).getAsString() : null;
	}

	private static void add(RngItem item) {
		if (BY_ID.put(item.id(), item) != null) {
			throw new IllegalStateException("Duplicate drop " + item.id());
		}

		item.aliases().forEach(alias -> BY_ALIAS.putIfAbsent(alias, item));
		BY_SKYBLOCK_ID.put(item.skyblockId(), item);
		BY_NAME.computeIfAbsent(normalise(item.name()), k -> new ArrayList<>()).add(item);
	}

	/** Every drop that can be shown. */
	public static List<RngItem> all() {
		return LISTED;
	}

	public static List<String> ids() {
		return LISTED.stream().map(RngItem::id).toList();
	}

	/** Finds an item by command ID or alias, also when it is not listed. */
	public static RngItem find(String id) {
		String key = id.toLowerCase(Locale.ROOT).strip();
		RngItem item = BY_ID.get(key);
		return item != null ? item : BY_ALIAS.get(key);
	}

	/** Whether every known book of a category is listed, so that an unknown book is none of the common ones. */
	public static boolean withoutCommonBooks(Category category) {
		return BY_ID.values().stream().noneMatch(i -> i.category() == category && i.kind() == RngItem.Kind.BOOK && !i.listed());
	}

	public static RngItem bySkyblockId(String id) {
		RngItem found = id == null ? null : BY_SKYBLOCK_ID.get(id);
		String[] parts = id == null || found != null ? new String[0] : id.split(";");

		// Not every rarity of a pet has an entry. Another rarity is still the same pet.
		if (parts.length == 2 && parts[1].matches("[0-8]")) {
			return inTier(BY_ID.values().stream().filter(i -> i.kind() == RngItem.Kind.PET && i.skyblockId().startsWith(parts[0] + ";")).toList(),
					Tier.values()[Integer.parseInt(parts[1])]);
		}

		return found;
	}

	/**
	 * Finds an item by the name used in chat.
	 *
	 * @param rgb colour of the name, used to tell pet rarities apart, or -1
	 */
	public static RngItem byName(String name, int rgb, boolean pet) {
		List<RngItem> found = BY_NAME.getOrDefault(normalise(pet ? name + " Pet" : name), Collections.emptyList());
		Tier tier = Tier.byColor(rgb);

		if (pet) {
			return inTier(found, tier);
		}

		// Items that were renamed keep their old name as an alias.
		RngItem item = found.isEmpty() ? BY_ALIAS.get(normalise(name).replace(' ', '_')) : found.getFirst();
		return item != null && item.kind() == RngItem.Kind.PET && tier != null ? inTier(BY_NAME.get(normalise(item.name())), tier) : item;
	}

	/**
	 * The pet in this rarity. Null when the rarity is not known, because it is never guessed. A rarity without an entry is
	 * based on one that is not listed, if there is any, so that leaving out a pet also leaves out its other rarities.
	 */
	private static RngItem inTier(List<RngItem> pets, Tier tier) {
		return tier == null ? null : pets.stream().filter(i -> i.tier() == tier).findFirst()
				.or(() -> pets.stream().min(Comparator.comparing(RngItem::listed)).map(i -> i.withTier(tier))).orElse(null);
	}

	/** The same pet in other rarities with the same colour. A message about one of them does not tell which it is. */
	public static List<RngItem> lookalikes(RngItem item) {
		return item == null || item.kind() != RngItem.Kind.PET ? List.of() : BY_NAME.getOrDefault(normalise(item.name()), List.of()).stream()
				.filter(i -> i.tier() != item.tier() && i.tier().color == item.tier().color).toList();
	}

	public static String normalise(String name) {
		return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
	}
}
