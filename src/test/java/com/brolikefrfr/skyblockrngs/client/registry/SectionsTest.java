package com.brolikefrfr.skyblockrngs.client.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class SectionsTest {
	private static boolean in(String item, String category) {
		return Sections.in(Registry.find(item), Category.byId(category));
	}

	private static boolean in(String item, String category, String sub) {
		return Sections.in(Registry.find(item), Category.byId(category), sub);
	}

	@Test
	void aDyeIsAlsoWhereItDrops() {
		assertTrue(in("mythological_dye", "dyes") && in("mythological_dye", "diana"));
		assertTrue(in("celeste_dye", "dyes") && in("celeste_dye", "wolf"));
		assertTrue(in("archfiend_dye", "dyes") && in("archfiend_dye", "blaze"));
		assertTrue(in("frostbitten_dye", "dyes") && in("frostbitten_dye", "mining"));
		assertTrue(in("necron_dye", "dyes") && in("necron_dye", "dungeons"));
		assertTrue(in("tentacle_dye", "kuudra", "Infernal") && in("tentacle_dye", "kuudra", "Basic") && !in("burning_kuudra_core", "kuudra", "Basic"));
		assertFalse(in("celeste_dye", "diana"));
		assertFalse(in("warden_heart", "dyes"), "only dyes are dyes");
	}

	@Test
	void fishingHasItsParts() {
		assertTrue(in("blobfish_diamond", "fishing", "Trophy fish") && in("blobfish_diamond", "fishing", "Lava fishing") && in("blobfish_diamond", "crimson", "Trophy fish"));
		assertFalse(in("blobfish_diamond", "fishing", "Water fishing"));
		assertTrue(in("tree_frog_diamond", "fishing", "Trophy frogs") && in("tree_frog_diamond", "fishing", "Water fishing") && in("tree_frog_diamond", "fishing", "Lotus Atoll"));
		assertFalse(in("tree_frog_diamond", "fishing", "Lava fishing") || in("tree_frog_diamond", "crimson"));
	}

	@Test
	void tiersAreKeptApart() {
		assertTrue(in("warden_heart", "revenant", "Tier V"));
		assertFalse(in("warden_heart", "revenant", "Tier IV"));
		assertTrue(in("necrons_handle", "dungeons", "Floor VII") && in("necrons_handle", "dungeons", "Master Mode"));
		assertFalse(in("necrons_handle", "dungeons", "Floor VI"));
	}

	@Test
	void everyItemIsInItsOwnCategoryAndInAPartOfIt() {
		for (RngItem item : Registry.all()) {
			assertEquals(item.category(), Sections.of(item).getFirst(), item.id());

			for (Category category : Sections.of(item)) {
				assertTrue(Sections.names(category).stream().anyMatch(sub -> Sections.in(item, category, sub)), item.id() + " in " + category.id());
			}
		}
	}

	@Test
	void everyPartHasItemsAndMostItemsHaveAPart() {
		int others = 0;

		for (Category category : Category.ALL) {
			List<String> names = Sections.names(category);
			assertTrue(names.size() > 1 || !names.contains(Sections.OTHER), category.id() + " has no parts");

			for (String sub : names) {
				List<String> items = Registry.all().stream().filter(i -> Sections.in(i, category, sub)).map(RngItem::id).toList();
				assertFalse(items.isEmpty(), sub);
				others += sub.equals(Sections.OTHER) ? items.size() : 0;
			}
		}

		assertTrue(others <= 12, others + " items are only in Other");
	}
}
