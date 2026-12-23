package com.brolikefrfr.skyblockrngs.client.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

class ConfigTest {
	@TempDir
	Path temp;
	private Path folder;
	private Config config;
	private final RngItem heart = Registry.find("warden_heart");

	@BeforeEach
	void start() {
		folder = temp.resolve("skyblockrngs");
		config = new Config(folder);
		config.load();
	}

	private Config reload() {
		Config again = new Config(folder);
		again.load();
		return again;
	}

	@Test
	void everythingIsSavedAndLoaded() {
		config.settings.set(Settings.QUEUE_LENGTH, 5).set(Settings.PETS, false).set(Settings.MASTER_VOLUME, 0.5);
		config.style.set(StyleOptions.GLOW_COLOR, 0xFF112233).set(StyleOptions.SOUND_ID, "custom:my drop.ogg");
		config.preset = "Mythic";
		config.category("revenant").set(StyleOptions.APPEAR, 700);
		config.rule(heart).favourite = true;
		config.rule(heart).style.set(StyleOptions.ITEM_SIZE, 200);
		config.rule(Registry.find("celeste_dye")).enabled = false;
		assertTrue(config.save());
		Config loaded = reload();
		assertEquals(5, loaded.settings.integer(Settings.QUEUE_LENGTH));
		assertFalse(loaded.settings.on(Settings.PETS));
		assertEquals(0.5f, loaded.settings.num(Settings.MASTER_VOLUME));
		assertEquals(0xFF112233, loaded.style.color(StyleOptions.GLOW_COLOR));
		assertEquals("custom:my drop.ogg", loaded.style.str(StyleOptions.SOUND_ID));
		assertEquals("Mythic", loaded.preset);
		assertEquals(200, loaded.styleFor(heart).num(StyleOptions.ITEM_SIZE));
		assertEquals(700, loaded.styleFor(heart).num(StyleOptions.APPEAR));
		assertTrue(loaded.rule(heart).favourite);
		assertFalse(loaded.rule(Registry.find("celeste_dye")).enabled);

		for (String file : List.of("config", "animations", "items", "dyes", "filters", "sounds")) {
			assertTrue(Files.exists(folder.resolve(file + ".json")), file);
		}
	}

	@Test
	void itemsInheritFromTheirCategoryAndThenFromEverything() {
		config.style.set(StyleOptions.APPEAR, 400).set(StyleOptions.IMPACT, 410);
		config.category("revenant").set(StyleOptions.APPEAR, 500);
		assertEquals(500, config.styleFor(heart).num(StyleOptions.APPEAR));
		assertEquals(410, config.styleFor(heart).num(StyleOptions.IMPACT));
		assertEquals(400, config.styleFor(Registry.find("chimera")).num(StyleOptions.APPEAR));
		config.rule(heart).style.set(StyleOptions.APPEAR, 600);
		assertEquals(600, config.styleFor(heart).num(StyleOptions.APPEAR));
		config.rule(heart).style.unset(StyleOptions.APPEAR);
		assertEquals(500, config.styleFor(heart).num(StyleOptions.APPEAR));
		config.rule(heart).preset = "Cinematic";
		assertEquals(900, config.styleFor(heart).num(StyleOptions.APPEAR));
	}

	@Test
	void damagedFilesAreBackedUpAndReplaced() throws IOException {
		Files.writeString(folder.resolve("config.json"), "{ this is not json");
		Files.writeString(folder.resolve("items.json"), "[]");
		Files.writeString(folder.resolve("filters.json"),
				"{\"version\":2,\"settings\":{\"filter.mode\":\"NO SUCH MODE\",\"filter.pets\":\"yes\",\"unknown\":1,\"filter.min_value\":-5}}");
		Files.writeString(folder.resolve("animations.json"),
				"{\"version\":2,\"preset\":\"Missing\",\"style\":{\"time.appear\":1e99,\"glow.color\":\"red\",\"time.impact\":null},\"categories\":7}");
		Files.writeString(folder.resolve("dyes.json"), "{\"version\":\"x\",\"items\":{\"celeste_dye\":{\"enabled\":[]}}}");
		Config loaded = reload();
		assertTrue(loaded.settings.on(Settings.ENABLED));
		assertEquals("RARE RNG DROPS", loaded.settings.str(Settings.MODE));
		assertTrue(loaded.settings.on(Settings.PETS));
		assertEquals(0, loaded.settings.num(Settings.MIN_VALUE));
		assertEquals(5000, loaded.style.num(StyleOptions.APPEAR));
		assertEquals("Classic", loaded.preset);
		assertTrue(loaded.save());

		try (Stream<Path> backups = Files.list(folder.resolve("backups"))) {
			assertTrue(backups.anyMatch(p -> p.getFileName().toString().startsWith("config.json.")));
		}
	}

	@Test
	void theOldSingleFileIsMigrated() throws IOException {
		Files.writeString(temp.resolve("skyblockrngs.json"), "{\"enabled\":false}");
		assertFalse(reload().settings.on(Settings.ENABLED));
		assertFalse(Files.exists(temp.resolve("skyblockrngs.json")));
		assertTrue(Files.exists(folder.resolve("backups").resolve("skyblockrngs-v1.json")));
	}

	@Test
	void undoRestoresEverything() {
		Config.Snapshot before = config.snapshot();
		config.style.set(StyleOptions.APPEAR, 999);
		config.rule(heart).enabled = false;
		config.category("dyes").set(StyleOptions.GLOW, false);
		config.preset = "Dye";
		config.restore(before);
		assertEquals(600, config.styleFor(heart).num(StyleOptions.APPEAR));
		assertNull(config.rule(heart).enabled);
		assertTrue(config.category("dyes").isEmpty());
		assertEquals("Classic", config.preset);
	}

	@Test
	void presetsCanBeSharedAndImported() {
		config.style.set(StyleOptions.APPEAR, 1234);
		assertNull(Presets.save("My Style!", config.globalStyle()));
		assertEquals("My Style", Presets.get("my style"));
		String code = Presets.share("My Style");
		assertTrue(Presets.delete("My Style"));
		assertNull(Presets.importText(code));
		assertEquals(1234, Presets.values("My Style").num(StyleOptions.APPEAR));
		assertNull(Presets.importText(code));
		assertEquals("My Style 2", Presets.lastImported());
		reload();
		assertNotNull(Presets.get("My Style 2"), "imported presets are saved");
		assertNull(Presets.rename("My Style 2", "Other"));
		assertNull(Presets.get("My Style 2"));
		assertNotNull(Presets.save("Classic", config.globalStyle()), "built-in presets are protected");
		assertNotNull(Presets.rename("Classic", "x"));
		assertFalse(Presets.delete("Classic"));
	}

	@Test
	void badImportsAreRefused() {
		int count = Presets.names().size();

		for (String text : new String[] {"", "hello", "SRNG1:???", "SRNG1:AAAA", "{}", "[]", "{\"name\":\"a\"}", "{\"name\":\"a\",\"version\":99,\"style\":{}}",
				"{\"name\":\"../\",\"style\":{}}"}) {
			assertNotNull(Presets.importText(text), text);
		}

		assertEquals(count, Presets.names().size());
	}

	@Test
	void presetNamesCannotLeaveTheFolder() throws IOException {
		assertNull(Presets.save("../../evil", config.globalStyle()));

		try (Stream<Path> files = Files.walk(temp)) {
			List<Path> evil = files.filter(p -> p.toString().contains("evil")).toList();
			assertEquals(1, evil.size());
			assertEquals(folder.resolve("presets"), evil.getFirst().getParent());
		}
	}
}
