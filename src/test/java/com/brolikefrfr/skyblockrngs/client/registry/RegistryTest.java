package com.brolikefrfr.skyblockrngs.client.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;

class RegistryTest {
	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void everyItemHasUsableData() {
		for (RngItem item : Registry.all()) {
			assertTrue(item.id().matches("[a-z0-9_]+"), item.id());
			assertTrue(BuiltInRegistries.ITEM.containsKey(Identifier.parse(item.model())), item.id() + " uses " + item.model());
			assertTrue(item.skin() == null || item.skin().matches("[0-9a-f]{50,64}"), item.id());
			assertTrue(item.skin() != null || !item.model().equals("minecraft:player_head"), item.id() + " is a head without a texture");
			assertTrue(item.chance() > 0 != (item.note() != null), item.id() + " needs a chance or a reason");
			assertTrue(item.kind() != RngItem.Kind.DYE || item.color() >= 0, item.id() + " has no colour");
			assertEquals(item, Registry.find(item.id()));
			assertEquals(item, Registry.bySkyblockId(item.skyblockId()));
		}
	}

	@Test
	void everyCategoryHasItemsAndAnIcon() {
		for (Category category : Category.ALL) {
			assertTrue(Registry.all().stream().anyMatch(i -> i.category() == category), category.id());
			assertNotNull(Registry.find(category.icon()), category.icon());
		}
	}

	@Test
	void theRequestedNamesWork() {
		for (String id : new String[] {"mythological_dye", "archfiend_dye", "frostbitten_dye", "celeste_dye", "midnight_dye", "pearlescent_dye", "pure_black_dye",
				"pure_white_dye", "chimera", "chimera_1", "high_class_archfiend_dice", "high_class_dice", "archfiend_dice", "judgement_core", "warden_heart",
				"overflux_capacitor", "necrons_handle", "dark_claymore", "divans_alloy", "shattered_locket", "legendary_scatha", "common_scatha"}) {
			assertNotNull(Registry.find(id), id);
		}
	}

	@Test
	void rarityColoursMatchTheGame() {
		assertEquals(0xFFAA00, Registry.find("warden_heart").accentColor());
		assertEquals(0xFF55FF, Registry.find("chimera").accentColor());
		assertEquals(0x6F6F0C, Registry.find("mythological_dye").accentColor());
		assertEquals(0xFFAA00, Registry.find("mythological_dye").rarityColor());
	}

	@Test
	void petRarityComesFromTheColour() {
		assertEquals("epic_ender_dragon", Registry.byName("Ender Dragon", 0xAA00AA, true).id());
		assertEquals("legendary_ender_dragon", Registry.byName("Ender Dragon", 0xFFAA00, true).id());
		assertNull(Registry.byName("Ender Dragon", -1, true));
	}

	@Test
	void thePhoenixHasTwoRedRarities() {
		assertEquals("special_phoenix", Registry.bySkyblockId("PHOENIX;7").id());
		assertEquals("very_special_phoenix", Registry.bySkyblockId("PHOENIX;8").id());
		assertEquals("special_phoenix", Registry.byName("Phoenix", 0xFF5555, true).id());
		assertEquals("0.0000167% (1 in 6,000,000)", Registry.find("phoenix").chanceText());
		assertEquals("0.00001% (1 in 10,000,000)", Registry.find("very_special_phoenix").chanceText());
		assertEquals("Very Special", Registry.find("very_special_phoenix").tier().title());
		assertEquals(1, Registry.lookalikes(Registry.find("phoenix")).size());
		assertTrue(Registry.lookalikes(Registry.find("legendary_ender_dragon")).isEmpty());
	}

	@Test
	void petsInARarityThatIsNotListedAreStillFound() {
		RngItem common = Registry.byName("Baby Yeti", 0xFFFFFF, true);
		RngItem legendary = Registry.byName("Baby Yeti", 0xFFAA00, true);
		assertEquals("BABY_YETI;0", common.skyblockId());
		assertEquals("BABY_YETI;4", legendary.skyblockId());
		assertEquals(Tier.LEGENDARY, legendary.tier());
		assertEquals(common.id(), legendary.id(), "they share their settings");
		assertEquals(legendary, Registry.bySkyblockId("BABY_YETI;4"));
		assertNull(Registry.bySkyblockId("NO_SUCH_PET;4"));
	}

	@Test
	void onlyPetsThatDropAreListed() {
		assertEquals(java.util.Set.of("legendary_ender_dragon", "epic_ender_dragon", "legendary_spirit", "epic_spirit", "legendary_snowman", "common_scatha",
				"legendary_ghoul", "special_phoenix", "very_special_phoenix"), Registry.all().stream().filter(i -> i.kind() == RngItem.Kind.PET).map(RngItem::id).collect(java.util.stream.Collectors.toSet()));
		assertTrue(Registry.byName("Scatha", 0xFFFFFF, true).listed());
		assertEquals("legendary_ghoul", Registry.byName("Ghoul", 0xFFAA00, true).id());
		assertEquals("legendary_ghoul", Registry.find("ghoul").id());

		// The other rarities of the Ghoul are based on the common one, which is left out.
		for (int color : new int[] {0xFFFFFF, 0x55FF55, 0x5555FF, 0xAA00AA}) {
			assertFalse(Registry.byName("Ghoul", color, true).listed());
		}

		for (String pet : new String[] {"Hound", "Bal", "Enderman", "Slug"}) {
			assertFalse(Registry.byName(pet, 0xFFFFFF, true).listed(), pet);
			assertFalse(Registry.byName(pet, 0xFFAA00, true).listed(), pet);
		}

		assertFalse(Registry.bySkyblockId("SLUG;3").listed());
	}

	@Test
	void chancesAreEasyToRead() {
		assertTrue(Registry.find("judgement_core").chanceText().matches("[0-9.]+% \\(1 in [0-9,.]+\\)"), Registry.find("judgement_core").chanceText());
		assertEquals("Shop item", Registry.find("pure_black_dye").chanceText());
	}

	@Test
	void readsIdsOfRealItems() {
		CompoundTag book = new CompoundTag();
		book.putString("id", "ENCHANTED_BOOK");
		CompoundTag enchantments = new CompoundTag();
		enchantments.putInt("ultimate_chimera", 1);
		book.put("enchantments", enchantments);
		assertEquals("ULTIMATE_CHIMERA;1", ItemStacks.skyblockId(book));
		enchantments.putInt("smite", 7);
		assertNull(ItemStacks.skyblockId(book), "combined books are not drops");

		CompoundTag pet = new CompoundTag();
		pet.putString("id", "PET");
		pet.putString("petInfo", "{\"type\":\"SCATHA\",\"tier\":\"LEGENDARY\"}");
		assertEquals("SCATHA;4", ItemStacks.skyblockId(pet));
		pet.putString("petInfo", "broken");
		assertNull(ItemStacks.skyblockId(pet));

		CompoundTag rune = new CompoundTag();
		rune.putString("id", "RUNE");
		CompoundTag runes = new CompoundTag();
		runes.putInt("COUTURE", 1);
		rune.put("runes", runes);
		assertEquals("COUTURE_RUNE;1", ItemStacks.skyblockId(rune));
	}
}
