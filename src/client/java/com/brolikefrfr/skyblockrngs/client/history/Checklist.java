package com.brolikefrfr.skyblockrngs.client.history;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.util.JsonFiles;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * How many of every item dropped, and which items the player checked off. Unlike the history it never forgets old drops,
 * and deleting a drop from the history does not change it.
 */
public final class Checklist {
	public static final Checklist INSTANCE = new Checklist();

	private final Map<String, Integer> dropped = new TreeMap<>();
	private final Set<String> checked = new TreeSet<>();
	private boolean automatic;

	private static Path file() {
		return Config.get().folder.resolve("checklist.json");
	}

	/** @param history the drops to start with when there is no checklist yet */
	public synchronized void load(List<History.Entry> history) {
		dropped.clear();
		checked.clear();
		automatic = false;
		JsonObject json = JsonFiles.read(file());

		if (json == null) {
			JsonFiles.backup(file(), Config.get().folder.resolve("backups"));
		}

		if (json == null || json.isEmpty()) {
			history.stream().filter(e -> e.item() != null && e.item().listed()).forEach(e -> dropped.merge(e.item().id(), e.quantity(), Integer::sum));

			if (!dropped.isEmpty()) {
				save();
			}

			return;
		}

		if (json.get("dropped") instanceof JsonObject counts) {
			counts.entrySet().forEach(e -> {
				int count = number(e.getValue());

				if (count > 0) {
					dropped.put(e.getKey(), count);
				}
			});
		}

		if (json.get("checked") != null && json.get("checked").isJsonArray()) {
			json.getAsJsonArray("checked").forEach(e -> {
				if (e.isJsonPrimitive()) {
					checked.add(e.getAsString());
				}
			});
		}

		automatic = json.get("automatic") != null && json.get("automatic").isJsonPrimitive() && json.get("automatic").getAsBoolean();
	}

	private static int number(JsonElement value) {
		try {
			return value.getAsInt();
		} catch (RuntimeException e) {
			return 0;
		}
	}

	/** Counts a real drop, also when its animation is turned off. */
	public synchronized void add(Drop drop) {
		if (drop.test() || drop.deleted() || drop.item() == null || !drop.item().listed()) {
			return;
		}

		dropped.merge(drop.item().id(), Math.max(1, drop.quantity()), Integer::sum);

		if (automatic) {
			checked.add(drop.item().id());
		}

		save();
	}

	public synchronized int count(RngItem item) {
		return dropped.getOrDefault(item.id(), 0);
	}

	/** How many different items dropped. */
	public synchronized int kinds() {
		return (int) Registry.all().stream().filter(item -> count(item) > 0).count();
	}

	public synchronized int total() {
		return Registry.all().stream().mapToInt(this::count).sum();
	}

	public synchronized boolean checked(RngItem item) {
		return checked.contains(item.id());
	}

	public synchronized void toggle(RngItem item) {
		if (!checked.remove(item.id())) {
			checked.add(item.id());
		}

		save();
	}

	/** Whether items are checked off by themselves when they drop. */
	public synchronized boolean automatic() {
		return automatic;
	}

	/** Turning it on also checks off everything that dropped before. */
	public synchronized void automatic(boolean on) {
		automatic = on;

		if (on) {
			checked.addAll(dropped.keySet());
		}

		save();
	}

	private void save() {
		// Only the copies are made here, so that a click never waits for the file.
		Map<String, Integer> counts = new TreeMap<>(dropped);
		Set<String> boxes = new TreeSet<>(checked);
		boolean on = automatic;
		Path target = file();
		History.WRITER.execute(() -> {
			JsonObject json = new JsonObject();
			json.addProperty("version", 1);
			json.addProperty("automatic", on);
			json.add("dropped", JsonFiles.GSON.toJsonTree(counts));
			json.add("checked", JsonFiles.GSON.toJsonTree(boxes));
			JsonFiles.write(target, json);
		});
	}
}
