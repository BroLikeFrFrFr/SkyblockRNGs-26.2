package com.brolikefrfr.skyblockrngs.client.registry;

import java.util.List;

/** A source of drops. Each one has its own JSON file in {@code assets/skyblockrngs/registry}. */
public record Category(String id, String name, String icon) {
	public static final List<Category> ALL = List.of(
			new Category("dyes", "Dyes", "mythological_dye"),
			new Category("diana", "Mythological Ritual", "minos_relic"),
			new Category("blaze", "Inferno Demonlord", "high_class_archfiend_dice"),
			new Category("enderman", "Voidgloom Seraph", "judgement_core"),
			new Category("revenant", "Revenant Horror", "warden_heart"),
			new Category("wolf", "Sven Packmaster", "overflux_capacitor"),
			new Category("spider", "Tarantula Broodfather", "digested_mosquito"),
			new Category("vampire", "Riftstalker Bloodfiend", "mcgrubbers_burger"),
			new Category("dungeons", "Catacombs", "necrons_handle"),
			new Category("kuudra", "Kuudra", "ananke_feather"),
			new Category("mining", "Mining", "divans_alloy"),
			new Category("fishing", "Fishing", "tiki_mask"),
			new Category("farming", "Garden and Farming", "overgrown_grass"),
			new Category("foraging", "Foraging and Galatea", "forests_favor"),
			new Category("crimson", "Crimson Isle", "flaming_fist"),
			new Category("dragons", "The End", "legendary_ender_dragon"),
			new Category("events", "Events and Other", "legendary_snowman"));

	public static Category byId(String id) {
		return ALL.stream().filter(c -> c.id.equals(id)).findFirst().orElse(null);
	}
}
