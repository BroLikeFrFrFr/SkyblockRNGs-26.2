package com.brolikefrfr.skyblockrngs.client.gui.components;

import java.util.ArrayList;
import java.util.List;

import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Sections;

/** The two lists that narrow items down to a category and then to a part of it. */
public final class SectionPicker {
	private static final String ALL = "All categories";
	private static final String EVERYTHING = "All sub categories";
	private Category category;
	private String sub;

	/** The second list only does something after a category was chosen. */
	public void draw(Ui ui, String id, int x, int y, int w, int h) {
		int half = (w - 4) / 2;
		List<String> categories = new ArrayList<>(List.of(ALL));
		Category.ALL.forEach(c -> categories.add(c.name()));
		ui.dropdown(id + " category", category == null ? ALL : category.name(), categories, x, y, half, h, v -> {
			category = Category.ALL.stream().filter(c -> c.name().equals(v)).findFirst().orElse(null);
			sub = null;
		});
		List<String> subs = new ArrayList<>(List.of(EVERYTHING));

		if (category != null) {
			subs.addAll(Sections.names(category));
		}

		ui.dropdown(id + " sub category", sub == null ? EVERYTHING : sub, subs, x + half + 4, y, w - half - 4, h, v -> sub = v.equals(EVERYTHING) ? null : v);
	}

	/** @param item null for a drop that is not in the list */
	public boolean matches(RngItem item) {
		return category == null || item != null && Sections.in(item, category, sub);
	}
}
