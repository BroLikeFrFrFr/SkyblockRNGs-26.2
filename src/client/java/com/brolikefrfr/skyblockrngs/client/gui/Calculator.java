package com.brolikefrfr.skyblockrngs.client.gui;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Source;
import com.brolikefrfr.skyblockrngs.client.registry.Sources;
import com.brolikefrfr.skyblockrngs.client.util.JsonFiles;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

/**
 * What the player typed into the drop chance calculator of the Items page. Every item has its own stats, only the dye
 * chance items are the same for every dye. Previews use these numbers too. Real drops use what the game says, and leave
 * their Magic Find here.
 */
public final class Calculator {
	public static final double MAX_STAT = 500;
	public static final double MAX_OTHER = 100;
	/** What the dye chance items give, in percent. */
	public static final double BUCKET = 1;
	public static final double CLOVER = 4;
	public static final double PALETTE = 1;
	public static final double MIRACLE_LEVEL = 0.1;
	/** Shown while the text is being styled, when the item has no Magic Find of its own. */
	private static final double EXAMPLE = 208;
	private static Calculator instance;

	/** The stats of one item. */
	public static final class Stats {
		/** Pet Luck is included for pets. */
		public double magicFind;
		public double overbloom;
		/** How many times Vincent multiplies the chance of this dye this SkyBlock year. */
		public int vincent = 1;

		private void limit() {
			magicFind = clamp(magicFind, MAX_STAT * 2);
			overbloom = clamp(overbloom, MAX_STAT * 2);
			vincent = Math.max(1, Math.min(3, vincent));
		}

		private boolean isDefault() {
			return magicFind == 0 && overbloom == 0 && vincent == 1;
		}
	}

	public boolean bucket;
	public boolean clover;
	public boolean palette;
	/** Level of the Miracle Chance attribute, 0 to 10. */
	public int miracle;
	/** Any other dye chance, in percent. */
	public double other;
	private Map<String, Stats> items = new TreeMap<>();

	private static Path file() {
		return Config.get().folder.resolve("calculator.json");
	}

	public static Calculator get() {
		if (instance == null) {
			JsonObject json = JsonFiles.read(file());

			try {
				instance = json == null ? null : JsonFiles.GSON.fromJson(json, Calculator.class);
			} catch (JsonParseException e) {
				instance = null;
			}

			instance = instance == null ? new Calculator() : instance;
			instance.limit();
		}

		return instance;
	}

	/** Reads the file again the next time it is needed. */
	public static void reload() {
		instance = null;
	}

	public void save() {
		limit();
		JsonObject json = JsonFiles.GSON.toJsonTree(this).getAsJsonObject();
		items.forEach((id, stats) -> {
			if (stats.isDefault()) {
				json.getAsJsonObject("items").remove(id);
			}
		});
		JsonFiles.write(file(), json);
	}

	private void limit() {
		other = clamp(other, MAX_OTHER);
		miracle = Math.max(0, Math.min(10, miracle));
		items = items == null ? new TreeMap<>() : items;
		items.values().removeIf(stats -> stats == null);
		items.values().forEach(Stats::limit);
	}

	private static double clamp(double value, double max) {
		return Double.isFinite(value) ? Math.max(0, Math.min(max, value)) : 0;
	}

	public Stats of(RngItem item) {
		return items.computeIfAbsent(item.id(), id -> new Stats());
	}

	/** Keeps the Magic Find of a real drop, so that the page of the item always has the last one. */
	public static void remember(Drop drop) {
		double magicFind = drop.magicFindNumber();

		if (magicFind <= 0 || drop.test() || drop.item() == null || Sources.of(drop.item()).stream().noneMatch(s -> s.stat() == Source.Stat.MAGIC_FIND)) {
			return;
		}

		get().of(drop.item()).magicFind = magicFind;
		get().save();
	}

	/** Everything that raises the chance of dyes, added together like in the game. */
	public double dyeBonus() {
		return (bucket ? BUCKET : 0) + (clover ? CLOVER : 0) + (palette ? PALETTE : 0) + miracle * MIRACLE_LEVEL + other;
	}

	/** The real chance in percent. */
	public double chance(RngItem item, Source source) {
		return chance(item, source, of(item).magicFind);
	}

	private double chance(RngItem item, Source source, double magicFind) {
		Stats stats = of(item);
		double base = source.chance() * (item.kind() == RngItem.Kind.DYE ? stats.vincent * (1 + dyeBonus() / 100) : 1);
		return source.withBase(base).chance(source.stat() == Source.Stat.OVERBLOOM ? stats.overbloom : magicFind);
	}

	/** A preview of this item with its stats, from its best source. */
	public static Drop test(RngItem item) {
		return get().preview(item, false);
	}

	/** @param everyLine show an example Magic Find when the item has none, so that its line can be styled */
	Drop preview(RngItem item, boolean everyLine) {
		Drop drop = Drop.test(item);
		List<Source> sources = Sources.of(item);
		double magicFind = of(item).magicFind;
		magicFind = everyLine && magicFind <= 0 ? EXAMPLE : magicFind;

		if (!sources.isEmpty() && item.note() == null) {
			Source best = sources.getFirst();
			drop = drop.withSource(best.exactly(chance(item, best, magicFind)));
			magicFind = everyLine || best.stat() == Source.Stat.MAGIC_FIND ? magicFind : 0;
		} else if (!everyLine) {
			magicFind = 0;
		}

		return magicFind > 0 ? drop.withContext("", number(magicFind) + "%") : drop;
	}

	public static String number(double value) {
		return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
	}
}
