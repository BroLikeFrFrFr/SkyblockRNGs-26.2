package com.brolikefrfr.skyblockrngs.client.gui;

import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.ItemRule;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

/** What the style pages are editing: everything, one category or one item. */
public record Scope(Category category, RngItem item) {
	public static final Scope GLOBAL = new Scope(null, null);

	public String name() {
		return item != null ? item.name() : category != null ? category.name() : "All drops";
	}

	/** The values that are changed. */
	public Values target() {
		Config config = Config.get();
		return item != null ? config.rule(item).style : category != null ? config.category(category.id()) : config.style;
	}

	/** The values with everything they inherit. */
	public Values resolved() {
		Config config = Config.get();
		return item != null ? config.styleFor(item) : config.categoryStyle(category);
	}

	/** Explains where the current value of an option comes from. */
	public String source(Option option) {
		Config config = Config.get();

		if (target().has(option)) {
			return this == GLOBAL || item == null && category == null ? "Changed from the preset. Click the arrow to undo." : "Set for " + name() + ". Click the arrow to inherit again.";
		}

		String preset = config.preset;

		if (item != null) {
			ItemRule rule = config.ruleOrNull(item);

			if (rule != null && rule.preset != null) {
				return "From this item's preset, " + rule.preset + ".";
			} else if (config.category(item.category().id()).has(option)) {
				return "Inherited from the category " + item.category().name() + ".";
			}
		}

		if (this != GLOBAL && config.style.has(option)) {
			return "Inherited from All drops.";
		}

		return Presets.values(preset).has(option) ? "From the preset " + preset + "." : "Default value.";
	}
}
