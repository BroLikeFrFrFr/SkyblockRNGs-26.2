package com.brolikefrfr.skyblockrngs.client.gui.pages;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.ItemRule;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.DropFilter;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Scope;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

/** Every supported drop, and the settings of a single one. */
public final class ItemsPage extends Page {
	private static final String NO_PRESET = "Same as the category";
	private static final int ROW = 24;
	private final Set<String> selected = new HashSet<>();
	private String query = "";
	private String category = "All categories";
	private String filter = "All items";

	@Override
	public String title() {
		return "Items";
	}

	@Override
	public boolean usesScope() {
		return true;
	}

	@Override
	public int draw(RngsScreen screen, Ui ui, int x, int y, int w) {
		return screen.scope().item() != null ? details(screen, ui, screen.scope().item(), x, y, w) : browser(screen, ui, x, y, w);
	}

	private boolean matches(RngItem item, Config config) {
		String text = query.toLowerCase(Locale.ROOT).strip();
		ItemRule rule = config.ruleOrNull(item);
		return (text.isEmpty() || (item.name() + " " + item.id()).toLowerCase(Locale.ROOT).contains(text))
				&& (category.equals("All categories") || item.category().name().equals(category))
				&& switch (filter) {
					case "Shown" -> DropFilter.enabled(item, config);
					case "Hidden" -> !DropFilter.enabled(item, config);
					case "Favourites" -> rule != null && rule.favourite;
					case "Customised" -> rule != null && !rule.isEmpty();
					case "Ultra rare" -> item.rarityClass() == RngItem.RarityClass.ULTRA;
					case "Rare" -> item.rarityClass() == RngItem.RarityClass.RARE;
					case "Pets" -> item.kind() == RngItem.Kind.PET;
					case "Books" -> item.kind() == RngItem.Kind.BOOK;
					default -> true;
				};
	}

	private int browser(RngsScreen screen, Ui ui, int x, int y, int w) {
		Config config = Config.get();
		ui.field("Find an item", query, "Find an item...", x, y, w, 17, true, t -> query = t);
		int half = (w - 4) / 2;
		List<String> categories = new ArrayList<>(List.of("All categories"));
		Category.ALL.forEach(c -> categories.add(c.name()));
		ui.dropdown("Category filter", category, categories, x, y + 20, half, 16, v -> category = v);
		ui.dropdown("Item filter", filter, List.of("All items", "Shown", "Hidden", "Favourites", "Customised", "Ultra rare", "Rare", "Pets", "Books"),
				x + half + 4, y + 20, half, 16, v -> filter = v);
		List<RngItem> items = Registry.all().stream().filter(i -> matches(i, config)).toList();
		int at = y + 41;

		if (ui.icon(selected.isEmpty() ? "\u2610" : "\u2611", selected.isEmpty() ? "Select everything listed" : "Clear the selection", x, at, 14, Theme.MUTED)) {
			if (selected.isEmpty()) {
				items.forEach(i -> selected.add(i.id()));
			} else {
				selected.clear();
			}
		}

		if (selected.isEmpty()) {
			ui.text(items.size() + " items", x + 18, at + 3, Theme.MUTED);
		} else {
			ui.text("" + selected.size(), x + 17, at + 3, Theme.ACCENT);
			int bw = (w - 38 - 12) / 5;
			bulk(screen, ui, "Show", x + 38, at, bw, r -> r.enabled = true);
			bulk(screen, ui, "Hide", x + 38 + (bw + 3), at, bw, r -> r.enabled = false);
			bulk(screen, ui, "Star", x + 38 + 2 * (bw + 3), at, bw, r -> r.favourite = true);
			bulk(screen, ui, "Reset", x + 38 + 3 * (bw + 3), at, bw, ItemsPage::reset);
			int px = x + 38 + 4 * (bw + 3);
			ui.dropdown("Preset for selected", "Preset", Presets.names(), px, at, bw, 15, name -> {
				forSelected(r -> r.preset = name);
				screen.changed();
			});
		}

		at += 19;

		for (RngItem item : items) {
			if (ui.visible(at, ROW)) {
				row(screen, ui, config, item, x, at, w);
			}

			at += ROW;
		}

		return at - y;
	}

	private static void reset(ItemRule rule) {
		rule.enabled = null;
		rule.favourite = false;
		rule.preset = null;
		rule.minValue = 0;
		rule.style.clear();
	}

	private void bulk(RngsScreen screen, Ui ui, String label, int x, int y, int w, Consumer<ItemRule> change) {
		if (ui.button(label, x, y, w, 15)) {
			forSelected(change);
			screen.changed();
		}
	}

	private void forSelected(Consumer<ItemRule> change) {
		selected.forEach(id -> change.accept(Config.get().rule(Registry.find(id))));
	}

	private void row(RngsScreen screen, Ui ui, Config config, RngItem item, int x, int y, int w) {
		ItemRule rule = config.ruleOrNull(item);
		boolean chosen = selected.contains(item.id());
		Shapes.roundRect(ui.g, x, y, w, ROW - 2, 4, ui.hover(x, y, w, ROW - 2) ? Theme.HOVER : Theme.PANEL);

		if (ui.icon(chosen ? "\u2611" : "\u2610", "Select " + item.name(), x + 1, y + 4, 14, chosen ? Theme.ACCENT : Theme.FAINT) && !selected.remove(item.id())) {
			selected.add(item.id());
		}

		ui.item(ItemStacks.of(item), x + 18, y + 3, 1);
		int textW = w - 38 - 92;
		ui.text(item.name(), x + 38, y + 3, textW, 0xFF000000 | item.rarityColor());
		String changes = rule != null && (rule.preset != null || !rule.style.isEmpty()) ? "Custom style - " : "";
		ui.text(changes + item.chanceText(), x + 38, y + 13, textW, Theme.MUTED);
		boolean favourite = rule != null && rule.favourite;
		int right = x + w;

		if (ui.icon("\u2605", (favourite ? "Unstar " : "Star ") + item.name(), right - 88, y + 4, 14, favourite ? Theme.WARNING : Theme.FAINT)) {
			config.rule(item).favourite = !favourite;
			screen.changed();
		}

		if (ui.icon("\u25B6", "Preview " + item.name(), right - 72, y + 4, 14, Theme.MUTED)) {
			screen.playOnScreen(com.brolikefrfr.skyblockrngs.client.detection.Drop.test(item), null);
		}

		if (ui.icon("\u270E", "Customise " + item.name(), right - 56, y + 4, 14, Theme.MUTED)) {
			screen.edit(new Scope(null, item), "Items");
		}

		boolean on = DropFilter.enabled(item, config);

		if (ui.toggle("Show " + item.name(), item.id(), on, right - 32, y + 5)) {
			config.rule(item).enabled = !on;
			screen.changed();
		}
	}

	private int details(RngsScreen screen, Ui ui, RngItem item, int x, int y, int w) {
		Config config = Config.get();
		ItemRule rule = config.rule(item);

		if (ui.button("< All items", x, y, 74, 17)) {
			screen.edit(Scope.GLOBAL, "Items");
			return 20;
		}

		int at = y + 23;
		ui.card(x, at, w, 50);
		ui.item(ItemStacks.of(item), x + 8, at + 9, 2);
		ui.text(item.name(), x + 48, at + 8, w - 54, 0xFF000000 | item.rarityColor());
		ui.text(item.tier().title() + " - " + item.category().name(), x + 48, at + 20, w - 54, Theme.MUTED);
		Double worth = Prices.INSTANCE.worth(item);
		ui.text("Base chance: " + item.chanceText() + (worth == null ? "" : ", worth about " + Prices.format(worth, false)), x + 48, at + 32, w - 54, Theme.MUTED);
		at += 56;
		ui.card(x, at, w, 82);
		boolean on = DropFilter.enabled(item, config);
		ui.text("Show this drop", x + 8, at + 8, Theme.TEXT);
		ui.text(rule.enabled == null ? "from your filters" : "your choice", x + 90, at + 8, w - 150, Theme.FAINT);

		if (rule.enabled != null && ui.icon("\u21BA", "Follow the filters", x + w - 50, at + 5, 14, Theme.ACCENT)) {
			rule.enabled = null;
			screen.changed();
		}

		if (ui.toggle("Show this drop", on, x + w - 32, at + 6)) {
			rule.enabled = !on;
			screen.changed();
		}

		ui.text("Favourite", x + 8, at + 26, Theme.TEXT);

		if (ui.toggle("Favourite", rule.favourite, x + w - 32, at + 24)) {
			rule.favourite = !rule.favourite;
			screen.changed();
		}

		ui.text("Preset", x + 8, at + 45, Theme.TEXT);
		List<String> presets = new ArrayList<>(List.of(NO_PRESET));
		presets.addAll(Presets.names());
		ui.dropdown("Item preset", rule.preset == null ? NO_PRESET : rule.preset, presets, x + w * 43 / 100, at + 41, w * 57 / 100 - 8, 16, v -> {
			rule.preset = v.equals(NO_PRESET) ? null : v;
			screen.changed();
		});
		ui.text("Minimum value", x + 8, at + 64, Theme.TEXT);
		ui.field("Item minimum value", OptionRow.coins(rule.minValue), "", x + w * 43 / 100, at + 60, w * 57 / 100 - 8, 16, false, text -> {
			try {
				rule.minValue = text.isBlank() ? 0 : Math.max(0, Math.min(1e12, OptionRow.amount(text)));
			} catch (NumberFormatException e) {
				// Not a number: the old value stays.
				return;
			}

			screen.changed();
		});
		at += 88;
		ui.text("Style just for this item", x + 2, at, Theme.ACCENT);
		at += 13;
		String[] pages = {"Animation Studio", "Text", "Effects", "Sounds"};
		int bw = (w - 9) / 4;

		for (int i = 0; i < pages.length; i++) {
			if (ui.button(pages[i].replace(" Studio", ""), x + i * (bw + 3), at, bw, 17)) {
				screen.open(pages[i]);
			}
		}

		at += 24;
		Values style = rule.style;

		if (style.isEmpty()) {
			return at - y + ui.paragraph("Nothing is changed for this item. It uses the style of its category, and then the style for all drops.", x + 4, at, w - 8, Theme.MUTED);
		}

		for (Option option : StyleOptions.SET.all()) {
			if (style.has(option) && option != StyleOptions.KEYFRAME_DATA) {
				screen.row(option, x, at, w);
				at += OptionRow.HEIGHT;
			}
		}

		if (ui.button("Remove all changes", x, at + 4, 110, 17)) {
			ui.confirm("Remove every style change of " + item.name() + "?", "Remove", () -> {
				style.clear();
				screen.changed();
			});
		}

		return at + 24 - y;
	}
}
