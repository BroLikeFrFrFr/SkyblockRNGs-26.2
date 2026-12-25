package com.brolikefrfr.skyblockrngs.client.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;

class HistoryTest {
	/** Files are written in the background, so they may still appear while the folder is being removed. */
	@TempDir(cleanup = CleanupMode.NEVER)
	static Path folder;
	private final History history = new History();

	@BeforeEach
	void start() {
		Config config = new Config(folder);
		config.load();
		Config.use(config);
	}

	private static Drop drop(boolean test) {
		Drop d = Drop.test(Registry.find("warden_heart"));
		return new Drop(d.item(), d.name(), d.nameColor(), d.title(), d.titleColor(), d.dropClass(), 1, "300%", d.origin(), false, false, null, null, test ? "TEST" : null);
	}

	@Test
	void previewsNeverCount() {
		history.add(drop(true), 5d);
		assertEquals(0, history.totalDrops());
		history.add(drop(false), 1000d);
		history.add(drop(false), null);
		assertEquals(2, history.totalDrops());
		assertEquals(2, history.count("warden_heart"));
		assertEquals(2, history.today());
		assertEquals(1000, history.totalValue());
		assertEquals("Warden Heart", history.best().name());
		assertTrue(history.newest().getFirst().replay().test(), "watching again does not count");
	}

	@Test
	void singleDropsCanBeDeleted() {
		for (int i = 0; i < 4; i++) {
			history.add(drop(false), 100d * i);
		}

		List<History.Entry> all = history.newest();
		history.remove(List.of(all.get(1)));
		assertEquals(List.of(300d, 100d, 0d), history.newest().stream().map(History.Entry::price).toList());
		history.remove(List.of(all.get(0), all.get(3)));
		assertEquals(List.of(100d), history.newest().stream().map(History.Entry::price).toList());
		history.remove(List.of(all.get(0)));
		assertEquals(1, history.totalDrops(), "deleting twice changes nothing");
	}

	@Test
	void equalDropsAreDeletedOneByOne() {
		history.add(drop(false), null);
		history.add(drop(false), null);
		history.remove(List.of(history.newest().getFirst()));
		assertEquals(1, history.totalDrops());
	}

	@Test
	void respectsTheSwitchAndTheLimit() {
		Config.get().settings.set(Settings.HISTORY, false);
		history.add(drop(false), null);
		assertEquals(0, history.totalDrops());
		Config.get().settings.set(Settings.HISTORY, true).set(Settings.HISTORY_LIMIT, 50);

		for (int i = 0; i < 60; i++) {
			history.add(drop(false), null);
		}

		assertEquals(50, history.totalDrops());
		Config.get().settings.set(Settings.HISTORY_LIMIT, 5000);

		for (int i = 0; i < 60; i++) {
			history.add(drop(false), null);
		}

		assertEquals(100, history.totalDrops(), "never more than 100");
	}

	@Test
	void csvIsSafe() {
		String csv = History.csv(List.of(new History.Entry(0, "x", "=1+1, \"quoted\"", null, 1, "RARE DROP!", null, null, "300%", false, false, 1234567d, null)));
		assertTrue(csv.contains("\"'=1+1, \"\"quoted\"\"\""), csv);
		assertTrue(csv.contains("1970-01-01T00:00:00Z"));
		assertTrue(csv.endsWith("1234567\n"));
	}
}
