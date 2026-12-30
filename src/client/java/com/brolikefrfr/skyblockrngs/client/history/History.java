package com.brolikefrfr.skyblockrngs.client.history;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Source;
import com.brolikefrfr.skyblockrngs.client.util.JsonFiles;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Real drops, stored only on this computer. Previews are never added. */
public final class History {
	public static final History INSTANCE = new History();

	/**
	 * @param price  total value in coins when it dropped, or null
	 * @param chance its chance in percent, or null when it is not known
	 */
	public record Entry(long time, String key, String name, String skyblockId, int quantity, String title, String category, String source,
			String magicFind, boolean lootshare, boolean meter, Double price, Double chance) {
		public RngItem item() {
			RngItem item = Registry.find(key);
			// It may have dropped before it was added to the list.
			return item != null || skyblockId != null ? item : Registry.byName(name, -1, false);
		}

		/** A copy for watching again. It is marked as a replay, so it is not counted twice. */
		public Drop replay() {
			RngItem item = item();
			Drop.Origin origin = item != null && item.kind() == RngItem.Kind.DYE ? Drop.Origin.DYE : Drop.Origin.DROP;
			return new Drop(item, name, -1, title, item != null ? item.rarityColor() : 0xFFAA00, null, quantity, magicFind, origin, lootshare, meter, null, null, "REPLAY")
					.withSource(chance == null || source == null ? null : new Source(chance, List.of(), source, List.of(), 0, Source.Stat.NONE));
		}
	}

	/** Saves in the background, one file after the other. */
	public static final ExecutorService WRITER = Executors.newSingleThreadExecutor(task -> {
		Thread thread = new Thread(task, "SkyblockRNGs history");
		thread.setDaemon(true);
		return thread;
	});
	private final List<Entry> entries = new ArrayList<>();

	private static Path file() {
		return Config.get().folder.resolve("history.json");
	}

	public synchronized void load() {
		entries.clear();
		JsonObject json = JsonFiles.read(file());

		if (json == null) {
			JsonFiles.backup(file(), Config.get().folder.resolve("backups"));
			return;
		}

		if (json.has("drops") && json.get("drops").isJsonArray()) {
			for (JsonElement element : json.getAsJsonArray("drops")) {
				try {
					Entry entry = JsonFiles.GSON.fromJson(element, Entry.class);

					if (entry != null && entry.key != null && entry.name != null && entry.quantity > 0) {
						entries.add(entry);
					}
				} catch (RuntimeException e) {
					continue;
				}
			}

			trim();
		}
	}

	public void add(Drop drop, Double price) {
		if (drop.test() || !Config.get().settings.on(Settings.HISTORY)) {
			return;
		}

		RngItem item = drop.item();
		add(new Entry(System.currentTimeMillis(), drop.key(), drop.name(), item == null ? null : item.skyblockId(), drop.quantity(), drop.title(),
				item == null ? null : item.category().id(), drop.from(), drop.magicFind(), drop.lootshare(), drop.meter(), price,
				drop.chance() > 0 ? drop.chance() : null));
	}

	synchronized void add(Entry entry) {
		entries.add(entry);
		trim();
		save();
	}

	/** Forgets the oldest drops above the limit. */
	private void trim() {
		int limit = Config.get().settings.integer(Settings.HISTORY_LIMIT);

		if (entries.size() > limit) {
			entries.subList(0, entries.size() - limit).clear();
		}
	}

	private void save() {
		List<Entry> copy = List.copyOf(entries);
		Path target = file();
		WRITER.execute(() -> {
			JsonObject json = new JsonObject();
			json.addProperty("version", 1);
			JsonArray drops = new JsonArray();
			copy.forEach(e -> drops.add(JsonFiles.GSON.toJsonTree(e)));
			json.add("drops", drops);
			JsonFiles.write(target, json);
		});
	}

	public synchronized void clear() {
		JsonFiles.backup(file(), Config.get().folder.resolve("backups"));
		entries.clear();
		save();
	}

	/** Deletes some drops for good. Two equal drops are still two, so only these very entries go. */
	public synchronized void remove(Collection<Entry> some) {
		if (entries.removeIf(entry -> some.stream().anyMatch(other -> other == entry))) {
			save();
		}
	}

	/** Newest first. */
	public synchronized List<Entry> newest() {
		return entries.reversed().stream().toList();
	}

	public synchronized int totalDrops() {
		return entries.size();
	}

	public synchronized int count(String key) {
		return (int) entries.stream().filter(e -> e.key.equals(key)).count();
	}

	public synchronized int today() {
		LocalDate today = LocalDate.now();
		return (int) entries.stream().filter(e -> Instant.ofEpochMilli(e.time).atZone(ZoneId.systemDefault()).toLocalDate().equals(today)).count();
	}

	public synchronized double totalValue() {
		return entries.stream().filter(e -> e.price != null).mapToDouble(Entry::price).sum();
	}

	/** The most valuable drop, or null when no prices are known. */
	public synchronized Entry best() {
		return entries.stream().filter(e -> e.price != null).max((a, b) -> Double.compare(a.price, b.price)).orElse(null);
	}

	/** Name of the item that dropped most often, or null. */
	public synchronized String mostCommon() {
		return entries.stream().collect(Collectors.groupingBy(Entry::name, Collectors.counting())).entrySet().stream()
				.max(Map.Entry.comparingByValue()).map(e -> e.getKey() + " (" + e.getValue() + ")").orElse(null);
	}

	public Path export(boolean csv) {
		Path target = Config.get().folder.resolve(csv ? "history-export.csv" : "history-export.json");
		String text = csv ? csv(newest()) : JsonFiles.GSON.toJson(newest());
		return JsonFiles.write(target, text) ? target : null;
	}

	static String csv(List<Entry> list) {
		StringBuilder text = new StringBuilder("time,item,skyblock_id,quantity,title,category,source,magic_find,loot_share,rng_meter,price\n");

		for (Entry e : list) {
			Object[] row = {DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(e.time)), e.name, e.skyblockId, e.quantity, e.title, e.category,
					e.source, e.magicFind, e.lootshare, e.meter, e.price == null ? null : String.format(java.util.Locale.ROOT, "%.0f", e.price)};

			for (int i = 0; i < row.length; i++) {
				String cell = row[i] == null ? "" : row[i].toString();
				// Cells that a spreadsheet would run as a formula are made plain text.
				cell = cell.matches("^[=+@-].*") ? "'" + cell : cell;
				text.append(i == 0 ? "" : ",").append(cell.matches(".*[\",\n].*") ? "\"" + cell.replace("\"", "\"\"") + "\"" : cell);
			}

			text.append('\n');
		}

		return text.toString();
	}
}
