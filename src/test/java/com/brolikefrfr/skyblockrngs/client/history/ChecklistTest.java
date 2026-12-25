package com.brolikefrfr.skyblockrngs.client.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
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
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

class ChecklistTest {
	private static final RngItem HEART = Registry.find("warden_heart");
	private static final RngItem DYE = Registry.find("celeste_dye");
	@TempDir(cleanup = CleanupMode.NEVER)
	Path folder;
	private final Checklist list = new Checklist();

	@BeforeEach
	void start() {
		Config config = new Config(folder);
		config.load();
		Config.use(config);
		list.load(List.of());
	}

	private static Drop drop(RngItem item, int amount, String label) {
		Drop d = Drop.test(item);
		return new Drop(d.item(), d.name(), d.nameColor(), d.title(), d.titleColor(), d.dropClass(), amount, "", d.origin(), false, false, null, null, label);
	}

	private static History.Entry entry(String key, int amount) {
		return new History.Entry(0, key, key, null, amount, "", null, null, "", false, false, null, null);
	}

	/** What a new start of the game would read. */
	private static Checklist again(List<History.Entry> history) throws Exception {
		History.WRITER.submit(() -> { }).get();
		Checklist next = new Checklist();
		next.load(history);
		return next;
	}

	@Test
	void onlyRealDropsCount() throws Exception {
		list.add(drop(HEART, 1, "TEST"));
		list.add(drop(HEART, 1, null).asDeleted());
		assertEquals(0, list.total());
		list.add(drop(HEART, 1, null));
		list.add(drop(HEART, 2, null));
		list.add(drop(DYE, 1, null));
		assertEquals(3, list.count(HEART), "a doubled drop is two");
		assertEquals(2, list.kinds());
		assertEquals(4, list.total());
		assertFalse(list.checked(HEART), "nothing is checked by itself at first");
		assertEquals(3, again(List.of()).count(HEART), "saved");
	}

	@Test
	void countsWithoutTheHistoryAndAboveItsLimit() {
		Config.get().settings.set(Settings.HISTORY, false);

		for (int i = 0; i < 150; i++) {
			list.add(drop(HEART, 1, null));
		}

		assertEquals(150, list.count(HEART));
	}

	@Test
	void checksByHandAndByItself() throws Exception {
		list.add(drop(HEART, 1, null));
		list.toggle(DYE);
		assertTrue(list.checked(DYE));
		assertEquals(0, list.count(DYE), "checking off is not a drop");
		list.automatic(true);
		assertTrue(list.checked(HEART), "earlier drops too");
		list.toggle(HEART);
		assertFalse(list.checked(HEART));
		list.add(drop(HEART, 1, "TEST"));
		assertFalse(list.checked(HEART), "a preview checks nothing");
		list.add(drop(HEART, 1, null));
		assertTrue(list.checked(HEART));
		Checklist next = again(List.of());
		assertTrue(next.automatic() && next.checked(HEART) && next.checked(DYE));
	}

	@Test
	void startsWithTheHistoryOnlyOnce() throws Exception {
		List<History.Entry> history = List.of(entry("warden_heart", 2), entry("warden_heart", 1), entry("something unknown", 1));
		assertEquals(3, again(history).count(HEART));
		assertEquals(3, again(history).count(HEART), "not added a second time");
		assertEquals(3, again(List.of()).count(HEART), "deleting history keeps the numbers");
	}

	@Test
	void damagedFileIsKeptAsABackup() throws Exception {
		Files.writeString(folder.resolve("checklist.json"), "{\"dropped\": oops");
		assertEquals(0, again(List.of()).total());

		try (var files = Files.list(folder.resolve("backups"))) {
			assertTrue(files.anyMatch(f -> f.getFileName().toString().startsWith("checklist.json")));
		}

		Files.writeString(folder.resolve("checklist.json"), "{\"version\":1,\"dropped\":{\"warden_heart\":\"x\",\"celeste_dye\":2},\"checked\":[{},\"celeste_dye\"]}");
		Checklist next = again(List.of());
		assertEquals(0, next.count(HEART));
		assertEquals(2, next.count(DYE));
		assertTrue(next.checked(DYE));
	}
}
