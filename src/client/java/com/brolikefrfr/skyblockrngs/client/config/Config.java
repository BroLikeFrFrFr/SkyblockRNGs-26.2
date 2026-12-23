package com.brolikefrfr.skyblockrngs.client.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.util.JsonFiles;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.fabricmc.loader.api.FabricLoader;

/** The player's settings, split over several files in {@code config/skyblockrngs}. */
public final class Config {
	public static final int VERSION = 2;
	private static final Predicate<Option> IS_FILTER = o -> o.page.equals("Filters");
	private static final Predicate<Option> IS_SOUND = o -> o.page.equals("Sounds");
	private static Config instance;

	public final Path folder;
	public final Values settings = new Values(Settings.SET);
	/** Changes on top of the active preset. */
	public final Values style = new Values(StyleOptions.SET);
	public String preset = Presets.DEFAULT;
	private final Map<String, Values> categoryStyles = new LinkedHashMap<>();
	private final Map<String, ItemRule> rules = new LinkedHashMap<>();
	private final Set<String> backedUp = new HashSet<>();

	public Config(Path folder) {
		this.folder = folder;
	}

	public static Config get() {
		if (instance == null) {
			instance = new Config(FabricLoader.getInstance().getConfigDir().resolve("skyblockrngs"));
		}

		return instance;
	}

	/** For tests. */
	public static void use(Config config) {
		instance = config;
	}

	/** Reads every file again. Damaged files are kept as backups and replaced by defaults. */
	public void load() {
		settings.clear();
		style.clear();
		categoryStyles.clear();
		rules.clear();
		preset = Presets.DEFAULT;

		for (String name : new String[] {"presets", "sounds", "backups"}) {
			try {
				Files.createDirectories(folder.resolve(name));
			} catch (IOException e) {
				SkyblockRNGs.LOGGER.warn("Could not create the {} folder", name, e);
			}
		}

		JsonObject main = open("config.json");
		settings.read(object(main, "settings"));
		settings.read(object(open("filters.json"), "settings"));
		JsonObject sounds = open("sounds.json");
		settings.read(object(sounds, "settings"));

		JsonObject animations = open("animations.json");

		if (animations.has("preset") && animations.get("preset").isJsonPrimitive()) {
			preset = animations.get("preset").getAsString();
		}

		style.read(object(animations, "style"));
		style.read(object(sounds, "style"));
		JsonObject categories = object(animations, "categories");

		if (categories != null) {
			categories.entrySet().forEach(e -> {
				if (Category.byId(e.getKey()) != null && e.getValue().isJsonObject()) {
					category(e.getKey()).read(e.getValue().getAsJsonObject());
				}
			});
		}

		readRules(open("items.json"));
		readRules(open("dyes.json"));
		migrateOldFile();
		Presets.load(folder.resolve("presets"));

		if (Presets.get(preset) == null) {
			preset = Presets.DEFAULT;
		}
	}

	private void readRules(JsonObject json) {
		JsonObject items = object(json, "items");

		if (items != null) {
			items.entrySet().forEach(e -> {
				if (e.getValue().isJsonObject()) {
					rules.put(e.getKey(), ItemRule.fromJson(e.getValue().getAsJsonObject()));
				}
			});
		}
	}

	/** Before version 2 everything was in one file next to the folder. */
	private void migrateOldFile() {
		Path old = folder.resolveSibling("skyblockrngs.json");

		if (!Files.exists(old)) {
			return;
		}

		JsonObject json = JsonFiles.read(old);

		if (json != null && json.has("enabled") && json.get("enabled").isJsonPrimitive()) {
			settings.set(Settings.ENABLED, json.get("enabled").getAsBoolean());
		}

		try {
			Files.move(old, folder.resolve("backups").resolve("skyblockrngs-v1.json"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
			SkyblockRNGs.LOGGER.warn("Could not move the old config file", e);
		}
	}

	private JsonObject open(String name) {
		Path file = folder.resolve(name);
		JsonObject json = JsonFiles.read(file);
		boolean current = json == null || json.isEmpty() || Integer.toString(VERSION).equals(String.valueOf(json.get("version")));

		if (json == null || !current) {
			JsonFiles.backup(file, folder.resolve("backups"));
		}

		return json == null ? new JsonObject() : json;
	}

	private static JsonObject object(JsonObject json, String key) {
		JsonElement element = json.get(key);
		return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
	}

	public boolean save() {
		JsonObject main = file();
		main.add("settings", settings.toJson(IS_FILTER.or(IS_SOUND).negate()));
		JsonObject filters = file();
		filters.add("settings", settings.toJson(IS_FILTER));
		JsonObject sounds = file();
		sounds.add("settings", settings.toJson(IS_SOUND));
		sounds.add("style", style.toJson(IS_SOUND));
		JsonObject animations = file();
		animations.addProperty("preset", preset);
		animations.add("style", style.toJson(IS_SOUND.negate()));
		JsonObject categories = new JsonObject();
		categoryStyles.forEach((id, values) -> {
			if (!values.isEmpty()) {
				categories.add(id, values.toJson());
			}
		});
		animations.add("categories", categories);
		boolean saved = write("config.json", main);
		saved &= write("filters.json", filters);
		saved &= write("sounds.json", sounds);
		saved &= write("animations.json", animations);
		saved &= write("items.json", rulesJson(false));
		saved &= write("dyes.json", rulesJson(true));
		return saved;
	}

	private JsonObject rulesJson(boolean dyes) {
		JsonObject items = new JsonObject();
		rules.forEach((id, rule) -> {
			RngItem item = Registry.find(id);

			if (!rule.isEmpty() && dyes == (item != null && item.kind() == RngItem.Kind.DYE)) {
				items.add(id, rule.toJson());
			}
		});
		JsonObject json = file();
		json.add("items", items);
		return json;
	}

	private static JsonObject file() {
		JsonObject json = new JsonObject();
		json.addProperty("version", VERSION);
		return json;
	}

	/** The first change of a session keeps a copy of the previous file. */
	private boolean write(String name, JsonObject json) {
		Path file = folder.resolve(name);

		if (backedUp.add(name) && Files.exists(file)) {
			JsonFiles.backup(file, folder.resolve("backups"));
		}

		return JsonFiles.write(file, json);
	}

	/** Everything that can be undone in the GUI. */
	public record Snapshot(Values settings, Values style, String preset, Map<String, Values> categories, Map<String, JsonObject> rules) {
	}

	public Snapshot snapshot() {
		Map<String, Values> categories = new LinkedHashMap<>();
		categoryStyles.forEach((id, values) -> categories.put(id, values.copy()));
		Map<String, JsonObject> items = new LinkedHashMap<>();
		rules.forEach((id, rule) -> items.put(id, rule.toJson()));
		return new Snapshot(settings.copy(), style.copy(), preset, categories, items);
	}

	public void restore(Snapshot snapshot) {
		settings.copyFrom(snapshot.settings);
		style.copyFrom(snapshot.style);
		preset = snapshot.preset;
		categoryStyles.clear();
		snapshot.categories.forEach((id, values) -> categoryStyles.put(id, values.copy()));
		rules.clear();
		snapshot.rules.forEach((id, json) -> rules.put(id, ItemRule.fromJson(json)));
	}

	/** Changes made for one category; empty when there are none. */
	public Values category(String id) {
		return categoryStyles.computeIfAbsent(id, k -> new Values(StyleOptions.SET));
	}

	/** The rule of an item, or null when nothing was changed for it. */
	public ItemRule ruleOrNull(RngItem item) {
		return item == null ? null : rules.get(item.id());
	}

	public ItemRule rule(RngItem item) {
		return rules.computeIfAbsent(item.id(), k -> new ItemRule());
	}

	public Values globalStyle() {
		return style.over(Presets.values(preset));
	}

	public Values categoryStyle(Category category) {
		return category == null ? globalStyle() : category(category.id()).over(globalStyle());
	}

	/** Whether the player changed how long this item's reveal takes. */
	public boolean ownTiming(RngItem item) {
		ItemRule rule = ruleOrNull(item);
		return Stream.of(style, item == null ? style : category(item.category().id()), rule == null ? style : rule.style)
				.anyMatch(v -> StyleOptions.SET.all().stream().anyMatch(o -> o.page.equals("Animation") && o.section.equals("Timing") && v.has(o)));
	}

	/** Global, then category, then item. An item with its own preset starts from that preset instead. */
	public Values styleFor(RngItem item) {
		if (item == null) {
			return globalStyle();
		}

		ItemRule rule = ruleOrNull(item);

		if (rule == null) {
			return categoryStyle(item.category());
		}

		return rule.style.over(rule.preset != null && Presets.get(rule.preset) != null
				? Presets.values(rule.preset) : categoryStyle(item.category()));
	}
}
