package com.brolikefrfr.skyblockrngs.client.detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.MobDrops;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

class DropFilterTest {
	@TempDir
	Path folder;
	private Config config;

	@BeforeEach
	void start() {
		config = new Config(folder);
		config.load();
		Config.use(config);
	}

	private static Drop drop(String id) {
		return Drop.test(Registry.find(id));
	}

	private String reject(Drop drop) {
		return DropFilter.reject(drop, config, Prices.INSTANCE.worth(drop));
	}

	@Test
	void defaultsShowExcitingDropsOnly() {
		assertNull(reject(drop("warden_heart")));
		assertEquals(DropFilter.CHEAP, reject(drop("bowl_of_fresh_air")));
		assertNotNull(reject(drop("revenant_viscera")), "a common item that the game calls a rare drop");
		assertNotNull(reject(drop("pure_black_dye")), "sold in a shop");
		assertNull(reject(drop("celeste_dye")));
		assertNull(reject(drop("holly_dye")), "on by default, although it is worth less than 15M");

		for (RngItem item : Registry.all()) {
			Double worth = Prices.INSTANCE.worth(item);
			assertTrue(!DropFilter.enabled(item, config) || Boolean.TRUE.equals(item.byDefault()) || (worth == null ? item.rarityClass() == RngItem.RarityClass.ULTRA : worth >= 15_000_000), item.id());
			assertTrue(item.kind() != RngItem.Kind.DYE || item.shopOnly() || worth < 15_000_000 || DropFilter.enabled(item, config), item.id());
		}
	}

	@Test
	void modes() {
		config.settings.set(Settings.MIN_VALUE, 0);
		config.settings.set(Settings.MODE, "ULTRA RARE ONLY");
		assertNotNull(reject(drop("bowl_of_fresh_air")));
		assertNull(reject(drop("warden_heart")));
		config.settings.set(Settings.MODE, "ALL SUPPORTED");
		assertNull(reject(drop("bowl_of_fresh_air")));
		assertNull(reject(drop("pure_black_dye")));
	}

	@Test
	void commonItemsAreRecognisedButNeverShown() {
		config.settings.set(Settings.MODE, "ALL SUPPORTED").set(Settings.MIN_VALUE, 0);

		for (String id : new String[] {"revenant_viscera", "recombobulator_3000", "superior_dragon_chestplate", "infernal_kuudra_core",
				"beheaded_horror", "fire_aspect_3", "sinful_dice", "summoning_ring", "enrager", "flake_the_fish", "couture_rune", "common_ghoul", "legendary_rat"}) {
			config.rule(Registry.find(id)).enabled = true;
			assertEquals("a common item", reject(drop(id)), id);
			assertFalse(Registry.ids().contains(id), id);
		}

		assertNull(Registry.find("bacte_fragment"));
		assertTrue(Registry.all().stream().allMatch(i -> i.chance() < 5));
	}

	@Test
	void ownChoicesWin() {
		config.settings.set(Settings.MODE, "ALL SUPPORTED");
		config.rule(Registry.find("celeste_dye")).enabled = false;
		config.rule(Registry.find("celeste_dye")).favourite = true;
		assertNotNull(reject(drop("celeste_dye")), "disabled stays disabled, even for dyes and favourites");
		config.settings.set(Settings.MODE, "ULTRA RARE ONLY");
		config.rule(Registry.find("bowl_of_fresh_air")).enabled = true;
		assertNull(reject(drop("bowl_of_fresh_air")));
		config.settings.set(Settings.ENABLED, false);
		assertNotNull(reject(drop("warden_heart")));
	}

	@Test
	void categoriesKindsAndSources() {
		config.settings.set(Settings.SET.byId("filter.category.revenant"), false);
		assertNotNull(reject(drop("warden_heart")));
		config.settings.set(Settings.BOOKS, false);
		assertNotNull(reject(drop("chimera")));
		config.settings.set(Settings.LOOTSHARE, false);
		assertNotNull(reject(drop("judgement_core").withLootshare()));
		assertNull(reject(drop("judgement_core")));
		assertNull(reject(drop("celeste_dye").withLootshare()), "always show dyes");
	}

	@Test
	void values() {
		config.settings.set(Settings.MIN_VALUE, 1_000_000);
		assertNotNull(DropFilter.reject(drop("warden_heart"), config, 500_000d));
		assertNull(DropFilter.reject(drop("warden_heart"), config, 2_000_000d));
		assertNull(DropFilter.reject(drop("warden_heart"), config, null), "without a price the most wanted drops are shown");
		assertNotNull(DropFilter.reject(drop("bowl_of_fresh_air"), config, null));
		config.rule(Registry.find("bowl_of_fresh_air")).enabled = true;
		assertNull(DropFilter.reject(drop("bowl_of_fresh_air"), config, 1d), "turned on by the player");
		config.settings.set(Settings.MODE, "CUSTOM").set(Settings.MIN_VALUE, 15_000_000);
		assertEquals(DropFilter.CHEAP, reject(drop("daedalus_stick")), "also in custom mode");
	}

	@Test
	void someItemsHaveTheirOwnDefault() {
		for (String mode : new String[] {"RARE RNG DROPS", "CUSTOM"}) {
			config.settings.set(Settings.MODE, mode);

			for (String id : new String[] {"dung_dye", "fossil_dye", "holly_dye", "mythological_dye", "manti_core", "shimmering_wool", "minos_relic",
					"wilsons_engineering_plans", "subzero_inverter", "end_stone_idol", "shredded_sinew", "severed_hand", "scythe_blade", "nature_spirit",
					"ever_regenerating_heart", "digested_mosquito", "mcgrubbers_burger"}) {
				assertNull(DropFilter.reject(drop(id), config, 1d), id);
				assertNull(DropFilter.reject(drop(id), config, null), id);
				assertTrue(DropFilter.enabled(Registry.find(id), config), id);
			}

			for (String id : new String[] {"bingo_blue_dye", "chocolate_dye", "pure_white_dye", "pure_black_dye"}) {
				assertEquals("off by default", DropFilter.reject(drop(id), config, 1e9), id);
				assertFalse(DropFilter.enabled(Registry.find(id), config), id);
			}
		}

		config.rule(Registry.find("chocolate_dye")).enabled = true;
		assertNull(reject(drop("chocolate_dye")), "the player turned it on");
		config.rule(Registry.find("manti_core")).enabled = false;
		assertNotNull(reject(drop("manti_core")), "the player turned it off");
		config.rule(Registry.find("minos_relic")).minValue = 1e12;
		assertEquals(DropFilter.CHEAP, reject(drop("minos_relic")), "its own minimum value still counts");
		config.settings.set(Settings.SET.byId("filter.category.revenant"), false);
		assertNotNull(reject(drop("severed_hand")), "a source that is turned off stays off");
	}

	@Test
	void chances() {
		assertEquals(208, MagicFind.parse("208%"));
		assertEquals(1208.5, MagicFind.parse("1,208.5"));
		assertEquals(-1, MagicFind.parse(null));
		assertEquals(100, MagicFind.chance(null, 60, 300), "never more than certain");
		Drop heart = drop("warden_heart");
		assertEquals(0.02, heart.chance(), 1e-9);
		assertEquals(0.08, heart.withChance(0, "300%").chance(), 1e-9);
		assertEquals(0.15, heart.withChance(0.05, "200%").chance(), 1e-9, "the chance of the mob that dropped it");
		assertEquals(0, heart.withMeter().chance(), "the RNG Meter is no luck");
		assertEquals(0, drop("kuudra_mandible").chance(), "not published");
		assertEquals(0.002, drop("dung_dye").withChance(0, "300%").chance(), 1e-9, "does not use Magic Find");
		assertEquals("0.08% chance (1 in 1,250)", com.brolikefrfr.skyblockrngs.client.animation.Placeholders.fill("{chance} chance ({odds})", heart.withChance(0, "300%"), ""));
		assertNull(com.brolikefrfr.skyblockrngs.client.animation.Placeholders.fill("{chance} chance", drop("kuudra_mandible"), ""));
	}

	@Test
	void mobNames() {
		assertEquals("Voidgloom Seraph IV", MobDrops.byTag("\u00A7c\u2620 \u00A7bVoidgloom Seraph IV \u00A7e210M\u00A7c\u2764"));
		assertEquals("Lord Jawbus", MobDrops.byTag("\u00A78[\u00A77Lv600\u00A78] \u00A7cLord Jawbus\u00A7r \u00A7a100M\u00A7f/\u00A7a100M\u00A7c\u2764"));
		assertEquals("Atoned Horror", MobDrops.byTag("\u2620 Atoned Horror 9.8M\u2764"));
		assertEquals("Barbarian Duke X", MobDrops.byTag("[Lv200] Barbarian Duke X 70M/70M\u2764"));
		assertEquals("Wither Skeleton", MobDrops.byTag("[Lv70] Corrupted Wither Skeleton 1/300,000\u2764"));
		assertEquals("Jumpin' Jack", MobDrops.byTag("[Lv5] Jumpin' Jack 20/20\u2764"));
		assertNull(MobDrops.byTag("Click to open"));
		assertNull(MobDrops.byTag("[Lv1] Pig 10/10\u2764"));
		MobDrops.all().forEach((mob, drops) -> drops.forEach((item, chance) -> assertTrue(item.listed() && chance > 0 && chance <= 5, mob + " " + item.id())));
		Registry.all().stream().filter(i -> !MobDrops.of(i.source()).isEmpty() && i.chance() > 0)
				.forEach(i -> assertEquals(i.chance(), MobDrops.of(i.source()).get(i), 1e-9, i.id()));
	}

	@Test
	void unlistedItemsNeedAStrongTitle() {
		Drop rare = new Drop(null, "Brand New Thing", -1, "RARE DROP!", 0, DropClass.RARE, 1, null, Drop.Origin.DROP, false, false, null, null, null);
		Drop crazy = new Drop(null, "Brand New Thing", -1, "CRAZY RARE DROP!", 0, DropClass.CRAZY_RARE, 1, null, Drop.Origin.DROP, false, false, null, null, null);
		assertNotNull(reject(rare));
		assertNull(reject(crazy));
	}

	@Test
	void recognisesSkyBlock() {
		assertTrue(SkyBlock.isHypixel("mc.hypixel.net:25565"));
		assertFalse(SkyBlock.isHypixel("nothypixel.net"));
		assertFalse(SkyBlock.isHypixel("hypixel.net.example.com"));
		assertTrue(SkyBlock.isSkyBlockTitle("\u00A7e\u00A7lSKYBLOCK CO-OP"));
		assertFalse(SkyBlock.isSkyBlockTitle("BED WARS"));
	}

	@Test
	void deletedDropsAreOffUntilThePlayerWantsThem() {
		Drop deleted = drop("judgement_core").withLabel(null).asDeleted();
		assertNotNull(reject(deleted));
		assertNull(reject(deleted.withLabel("TEST")), "previews always work");
		config.settings.set(Settings.HELMET_DELETED, true);
		assertNull(reject(deleted));
	}
}