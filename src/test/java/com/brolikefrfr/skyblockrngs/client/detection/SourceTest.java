package com.brolikefrfr.skyblockrngs.client.detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.detection.chat.ChatMessage;
import com.brolikefrfr.skyblockrngs.client.detection.chat.RewardParser;
import com.brolikefrfr.skyblockrngs.client.gui.Calculator;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Source;
import com.brolikefrfr.skyblockrngs.client.registry.Sources;

import net.minecraft.network.chat.Component;

class SourceTest {
	private static final double TINY = 1e-12;

	private static Sources.Mob mob(String tag) {
		return Sources.mob(tag, false);
	}

	private static String name(String tag) {
		return mob(tag) == null ? null : mob(tag).name();
	}

	/** The drop from a chat message, after a mob with this name died. */
	private static Drop drop(String message, String tag, String place) {
		RewardParser parser = new RewardParser();
		Drop drop = null;

		for (String line : message.split("\\|")) {
			var reward = parser.parse(ChatMessage.of(Component.literal(line), "Steve", 1000));
			drop = reward == null ? drop : reward.toDrop(reward.item());
		}

		Source killed = tag == null ? null : Sources.from(drop.item(), List.of(Sources.mob(tag, false)));
		return SourceFinder.find(drop, killed, place);
	}

	@Test
	void everyListedItemHasItsSources() {
		Set<String> listed = Registry.all().stream().filter(RngItem::listed).map(RngItem::id).collect(Collectors.toSet());
		assertEquals(listed, Set.copyOf(Sources.items()));

		for (RngItem item : Registry.all()) {
			if (!item.listed()) {
				continue;
			}

			List<Source> sources = Sources.of(item);
			assertFalse(sources.isEmpty(), item.id());
			sources.forEach(s -> assertTrue(s.chance() >= 0 && s.chance() < 5 && !s.label().isBlank() && (s.from() == null) != s.mobs().isEmpty(), item.id()));

			for (int i = 1; i < sources.size(); i++) {
				assertTrue(sources.get(i).chance() <= sources.get(i - 1).chance(), item.id() + " is sorted");
			}

			if (item.note() == null) {
				assertEquals(item.chance(), sources.getFirst().chance(), item.chance() * 1e-6, item.id() + ": the list shows the best chance");
			}
		}
	}

	@Test
	void mobNames() {
		assertEquals("Voidgloom Seraph IV", name("\u00A7c\u2620 \u00A7bVoidgloom Seraph IV \u00A7e210M\u00A7c\u2764"));
		assertEquals("Lord Jawbus", name("\u00A78[\u00A77Lv600\u00A78] \u00A7cLord Jawbus\u00A7r \u00A7a100M\u00A7f/\u00A7a100M\u00A7c\u2764"));
		assertEquals("Revenant Horror V", name("\u2620 Atoned Horror 9.8M\u2764"));
		assertEquals("Barbarian Duke X", name("[Lv200] Barbarian Duke X 70M/70M\u2764"));
		assertEquals("Wither Skeleton", name("[Lv70] Corrupted Wither Skeleton 1/300,000\u2764"));
		assertEquals("Jumpin' Jack", name("[Lv5] Jumpin' Jack 20/20\u2764"));
		assertEquals("Superior Dragon", name("SUPERIOR DRAGON"));
		assertNull(mob("Click to open"));
		assertNull(mob("[Lv1] Pig 10/10\u2764"));
		assertEquals(new Sources.Mob("Runic mob", 120, true), mob("[Lv120] Runic Pig 10/10\u2764"));
		assertEquals(new Sources.Mob("Runic mob", 7, true), Sources.mob("[Lv7] Pig 10/10\u2764", true), "a purple name");
		assertTrue(Sources.mob("[Lv42] Enderman 10/10\u2764", true).runic());
	}

	@Test
	void mythologicalMobsHaveTheirOwnChance() {
		String dye = "WOW! Steve found a Mythological Dye!";
		assertEquals(0.0001, drop(dye, "[Lv50] Blessed Minos Hunter 1M/1M\u2764", "").chance(), TINY);
		assertEquals(0.0001, drop(dye, "[Lv260] Empyrean Siamese Lynx 1M/1M\u2764", "").chance(), TINY);
		assertEquals(0.0004, drop(dye, "[Lv260] Exalted Minotaur 1M/1M\u2764", "").chance(), TINY);
		assertEquals(0.01, drop(dye, "[Lv750] Empyrean King Minos 1M/1M\u2764", "").chance(), TINY);
		assertEquals(0.01, drop(dye, "[Lv750] Manticore 1M/1M\u2764", "").chance(), TINY);
		assertEquals("King Minos", drop(dye, "[Lv750] King Minos 1M/1M\u2764", "").from());
		assertEquals(0.04, drop(dye + "\nAn unbelievable 1/10,000 (0.01%) chance! (+300 Magic Find)", "[Lv750] Empyrean King Minos 1M/1M\u2764", "").chance(), 1e-9);
		assertEquals(0.4 * 4, drop("RARE DROP! Daedalus Stick (+300% Magic Find)", "[Lv260] Empyrean Minotaur 1M/1M\u2764", "").chance(), 1e-9);
		assertEquals(0.3 * 4, drop("RARE DROP! Daedalus Stick (+300% Magic Find)", "[Lv260] Venerable Minotaur 1M/1M\u2764", "").chance(), 1e-9);
	}

	@Test
	void runicMobsGoByLevel() {
		String dye = "WOW! Steve found a Periwinkle Dye!";
		assertEquals(0.00025, drop(dye, "[Lv10] Runic Zombie 1/1\u2764", "").chance(), TINY);
		assertEquals(0.0005, drop(dye, "[Lv50] Runic Zombie 1/1\u2764", "").chance(), TINY);
		assertEquals(0.002, drop(dye, "[Lv199] Runic Zombie 1/1\u2764", "").chance(), TINY);
		assertEquals(0.004, drop(dye, "[Lv200] Runic Enderman 1/1\u2764", "").chance(), TINY);
	}

	@Test
	void statedChances() {
		assertEquals(0.002, SourceFinder.odds("An unbelievable 1/50,000 (0.002%) chance! (+300 Magic Find)"), TINY);
		assertEquals(0, SourceFinder.odds("WOW!"));
		String text = "WOW! Steve found a Mythological Dye!\nAn unbelievable 1/%s chance! (+300 Magic Find)";
		Drop sphinx = drop(String.format(text, "50,000 (0.002%)"), null, "");
		assertEquals(0.008, sphinx.chance(), 1e-9, "the base chance, and Magic Find is added");
		Drop counted = drop(String.format(text, "12,500 (0.008%)"), "[Lv600] Sphinx 1/1\u2764", "");
		assertEquals(0.008, counted.chance(), 1e-9, "Magic Find is not added twice");
		Drop vincent = drop(String.format(text, "25,000 (0.004%)"), "[Lv600] Sphinx 1/1\u2764", "");
		assertEquals(0.016, vincent.chance(), 1e-9, "Vincent doubled it");
		assertTrue(RewardParser.tellsChance("  An unbelievable 1/50,000 (0.002%) chance! (+300 Magic Find)"));
		assertFalse(RewardParser.tellsChance("Alex: An unbelievable 1/50,000 (0.002%) chance!"));
	}

	@Test
	void placesAndTitles() {
		String chest = "  BEDROCK CHEST REWARDS|    Implosion";
		assertEquals(0.1423, drop(chest, null, "F7").chance(), TINY);
		assertEquals(0.18, drop(chest, null, "M7").chance(), TINY);
		assertEquals("Vanguard Corpse", drop("  VANGUARD CORPSE LOOT! |    Shattered Locket", null, "").from());
		assertEquals(0.0004, drop("  LAPIS CORPSE LOOT! |    Frostbitten Dye", null, "").chance(), TINY);
		assertEquals(0.004, drop("  TUNGSTEN CORPSE LOOT! |    Frostbitten Dye", null, "").chance(), TINY);
		assertEquals("M7", Place.sidebar(List.of("SKYBLOCK", " \u23E3 The Catacombs (M7)")));
		assertEquals("T5", Place.sidebar(List.of("\u23E3 Kuudra's Hollow (T5)")));
		assertEquals("", Place.sidebar(List.of("Village (T9)")));
		assertEquals("M7", Place.menu("Master Mode The Catacombs - Floor VII"));
		assertEquals("F4", Place.menu("The Catacombs - Floor IV"));
		assertEquals("T3", Place.menu("Kuudra - Burning"));
		assertEquals("", Place.menu("Auction House"));
		RngItem tentacle = Registry.find("tentacle_dye");
		assertEquals(0.005, Sources.from(tentacle, "T4", true).chance(), TINY);
		RngItem dragon = Registry.find("legendary_ender_dragon");
		assertEquals(0.1, Sources.from(dragon, "4 EYES", true).chance(), TINY);
	}

	@Test
	void calculator(@TempDir Path folder) {
		Config.use(new Config(folder));
		Calculator.reload();
		Calculator calc = Calculator.get();
		RngItem pearl = Registry.find("pearlescent_dye");
		RngItem necron = Registry.find("necron_dye");
		RngItem dung = Registry.find("dung_dye");
		RngItem heart = Registry.find("warden_heart");
		double base = Sources.of(pearl).getFirst().chance();
		assertEquals(base, chance(pearl), TINY);
		assertNull(Calculator.test(pearl).magicFind(), "nothing is made up");
		calc.of(pearl).magicFind = 300;
		assertEquals(base * 4, chance(pearl), TINY);
		assertEquals(0.02, chance(heart), TINY, "Magic Find belongs to one item");
		calc.bucket = calc.clover = calc.palette = true;
		calc.miracle = 10;
		assertEquals(7, calc.dyeBonus(), 1e-9);
		calc.of(pearl).vincent = 3;
		assertEquals(base * 3 * 1.07 * 4, chance(pearl), TINY);
		assertEquals("300%", Calculator.test(pearl).magicFind());
		assertEquals(0.02, chance(heart), TINY, "only dyes get the dye bonus");
		calc.of(necron).magicFind = 300;
		assertEquals(0.04 * 1.07, chance(necron), TINY, "chests have no Magic Find, and Vincent belongs to one dye");
		assertNull(Calculator.test(necron).magicFind());
		calc.of(dung).overbloom = 100;
		assertEquals(0.002 * 1.07 * 2, chance(dung), TINY);
		calc.of(heart).magicFind = 9999;
		calc.save();
		Calculator.reload();
		assertEquals(base * 3 * 1.07 * 4, chance(pearl), TINY, "remembered");
		assertEquals(2 * Calculator.MAX_STAT, Calculator.get().of(heart).magicFind);
		assertEquals(0, Calculator.test(Registry.find("kuudra_mandible")).chance(), "not published");
		Calculator.reload();
	}

	@Test
	void realDropsFillInTheirMagicFind(@TempDir Path folder) {
		Config.use(new Config(folder));
		Calculator.reload();
		RngItem pearl = Registry.find("pearlescent_dye");
		RngItem celeste = Registry.find("celeste_dye");
		RngItem necron = Registry.find("necron_dye");
		Calculator.get().clover = true;
		Calculator.get().of(pearl).vincent = 2;
		Calculator.remember(Drop.test(pearl).withContext("", "300%"));
		assertEquals(0, Calculator.get().of(pearl).magicFind, "a test is not a real drop");
		Calculator.remember(Drop.test(pearl).withLabel(null).withContext("", "1,012.5%"));
		assertEquals(2 * Calculator.MAX_STAT, Calculator.get().of(pearl).magicFind);
		Calculator.remember(Drop.test(pearl).withLabel(null).withContext("", "+312"));
		Calculator.remember(Drop.test(pearl).withLabel(null));
		Calculator.remember(Drop.test(necron).withLabel(null).withContext("", "250%"));
		Calculator.reload();
		assertEquals(312, Calculator.get().of(pearl).magicFind, "remembered, and a message without Magic Find changes nothing");
		assertEquals(2, Calculator.get().of(pearl).vincent);
		assertEquals(0, Calculator.get().of(necron).magicFind, "Magic Find does not change chests");
		assertEquals(0, Calculator.get().of(celeste).magicFind, "nothing carries over to another dye");
		assertEquals(Sources.of(celeste).getFirst().chance() * 1.04, chance(celeste), TINY, "but the dye chance items do");
		Calculator.reload();
	}

	/** What the calculator says, which the preview has to show as well. */
	private static double chance(RngItem item) {
		double chance = Calculator.get().chance(item, Sources.of(item).getFirst());
		assertEquals(chance, Calculator.test(item).chance(), TINY, item.id());
		return chance;
	}
}
