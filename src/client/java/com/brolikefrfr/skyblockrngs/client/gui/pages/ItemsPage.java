package com.brolikefrfr.skyblockrngs.client.gui.pages;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.ItemRule;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.DropFilter;
import com.brolikefrfr.skyblockrngs.client.gui.Calculator;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Scope;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.gui.components.SectionPicker;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Sections;
import com.brolikefrfr.skyblockrngs.client.registry.Source;
import com.brolikefrfr.skyblockrngs.client.registry.Sources;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

/** Every supported drop, and the settings of a single one. */
public final class ItemsPage extends Page {
	private static final String NO_PRESET = "Same as the category";
	private static final int ROW = 24;
	private final Set<String> selected = new HashSet<>();
	private String query = "";
	private final SectionPicker section = new SectionPicker();
	private String filter = "All items";
	/** The item whose sources and chances are shown instead of its settings. */
	private String chancesOf;
	private double listScroll;
	private int listHeight;
	private boolean unsaved;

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
		RngItem item = screen.scope().item();

		if (unsaved && !ui.held) {
			unsaved = false;
			Calculator.get().save();
		}

		if (item == null) {
			chancesOf = null;
			return listHeight = browser(screen, ui, x, y, w);
		}

		boolean chances = item.id().equals(chancesOf);

		if (ui.button("< All items", x, y, 74, 17)) {
			screen.edit(Scope.GLOBAL, "Items");
			ui.scrollTo("Items", listScroll);
			return listHeight;
		}

		int tab = (w - 82) / 2;

		if (ui.button("Drop chances", x + 78, y, tab, 17, chances, "Where it drops, and your real chance")) {
			show(ui, item);
		}

		if (ui.button("Item settings", x + 82 + tab, y, tab, 17, !chances, "")) {
			chancesOf = null;
			ui.scrollTo("Items", 0);
		}

		int top = 23 + header(ui, item, x, y + 23, w);
		return top + (chances ? chances(screen, ui, item, x, y + top, w) : details(screen, ui, item, x, y + top, w));
	}

	private void show(Ui ui, RngItem item) {
		chancesOf = item.id();
		ui.scrollTo("Items", 0);
	}

	private boolean matches(RngItem item, Config config) {
		String text = query.toLowerCase(Locale.ROOT).strip();
		ItemRule rule = config.ruleOrNull(item);
		return (text.isEmpty() || (item.name() + " " + item.id()).toLowerCase(Locale.ROOT).contains(text))
				&& section.matches(item)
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
		int half = (w - 4) / 2;
		ui.field("Find an item", query, "Find an item...", x, y, half, 17, true, t -> query = t);
		ui.dropdown("Item filter", filter, List.of("All items", "Shown", "Hidden", "Favourites", "Customised", "Ultra rare", "Rare", "Pets", "Books"),
				x + half + 4, y, w - half - 4, 17, v -> filter = v);
		section.draw(ui, "Item", x, y + 20, w, 16);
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
			ui.text(items.size() + (items.size() == 1 ? " item. Click it" : " items. Click one") + " to see where it drops.", x + 18, at + 3, w - 20, Theme.MUTED);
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
		ui.tip(x + 18, y, w - 110, ROW - 2, "Where it drops, and your real chance");
		ui.mark("Chances of " + item.name(), x + 18, y, w - 110, ROW - 2);

		if (ui.clicked(x + 18, y, w - 110, ROW - 2)) {
			listScroll = ui.scrolled("Items");
			screen.edit(new Scope(null, item), "Items");
			show(ui, item);
		}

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
			screen.playOnScreen(Calculator.test(item), null);
		}

		if (ui.icon("\u270E", "Customise " + item.name(), right - 56, y + 4, 14, Theme.MUTED)) {
			listScroll = ui.scrolled("Items");
			ui.scrollTo("Items", 0);
			screen.edit(new Scope(null, item), "Items");
		}

		boolean on = DropFilter.enabled(item, config);

		if (ui.toggle("Show " + item.name(), item.id(), on, right - 32, y + 5)) {
			config.rule(item).enabled = !on;
			screen.changed();
		}
	}

	private static int header(Ui ui, RngItem item, int x, int y, int w) {
		ui.card(x, y, w, 50);
		ui.item(ItemStacks.of(item), x + 8, y + 9, 2);
		ui.text(item.name(), x + 48, y + 8, w - 54, 0xFF000000 | item.rarityColor());
		ui.text(item.tier().title() + " - " + String.join(", ", Sections.of(item).stream().map(Category::name).toList()), x + 48, y + 20, w - 54, Theme.MUTED);
		Double worth = Prices.INSTANCE.worth(item);
		ui.text((item.chance() > 0 ? "Best base chance: " : "") + item.chanceText() + (worth == null ? "" : ", worth about " + Prices.format(worth, false)), x + 48, y + 32, w - 54,
				Theme.MUTED);
		return 56;
	}

	/** Every source of an item, with a calculator for the real chance. */
	private int chances(RngsScreen screen, Ui ui, RngItem item, int x, int y, int w) {
		List<Source> sources = Sources.of(item);
		boolean dye = item.kind() == RngItem.Kind.DYE;
		int at = y;

		if (sources.stream().anyMatch(s -> s.chance() > 0)) {
			at += stats(screen, ui, item, sources, dye, x, at, w) + 6;
			at += dye ? dyeItems(screen, ui, x, at, w) + 6 : 0;

			if (item.note() != null) {
				at += ui.paragraph(item.note().startsWith("Upgraded") ? "Only the Common pet drops. These are its chances, and you can upgrade it." : item.note() + ".", x + 4, at, w - 8,
						Theme.WARNING) + 4;
			}
		}

		ui.text("Where it drops", x + 2, at, Theme.ACCENT);
		at += 13;

		for (Source source : sources) {
			int names = ui.height(source.label(), w - 16);
			double real = Calculator.get().chance(item, source);
			boolean changed = source.chance() > 0 && Math.abs(real - source.chance()) > source.chance() * 1e-9;
			int height = names + 21 + (changed ? 11 : 0);

			if (ui.visible(at, height)) {
				ui.card(x, at, w, height);
				ui.paragraph(source.label(), x + 8, at + 5, w - 16, Theme.TEXT);
				ui.text(source.chance() > 0 ? "Base " + text(source.chance()) : item.note() == null ? "Not a random drop" : item.note(), x + 8, at + names + 8, w - 16, Theme.MUTED);

				if (changed) {
					ui.text("Yours " + text(real), x + 8, at + names + 19, w - 16, Theme.ACCENT);
				}
			}

			at += height + 4;
		}

		return at - y;
	}

	private static String text(double chance) {
		return RngItem.percent(chance) + " (" + RngItem.odds(chance) + ")";
	}

	/** The stats of this item. They change nothing for any other item. */
	private int stats(RngsScreen screen, Ui ui, RngItem item, List<Source> sources, boolean dye, int x, int y, int w) {
		Calculator.Stats own = Calculator.get().of(item);
		boolean luck = sources.stream().anyMatch(s -> s.stat() == Source.Stat.MAGIC_FIND);
		boolean overbloom = sources.stream().anyMatch(s -> s.stat() == Source.Stat.OVERBLOOM);
		int rows = (luck ? 1 : 0) + (overbloom ? 1 : 0) + (dye ? 1 : 0);
		String these = sources.size() == 1 ? "this chance." : "these chances.";
		String stat = item.kind() == RngItem.Kind.PET ? "Magic Find + Pet Luck" : "Magic Find";
		String help = !luck && !overbloom && !dye ? "Magic Find does not change " + these
				: "Base chance" + (dye ? " x Vincent x (1 + dye chance)" : "") + (luck ? " x (1 + " + (stat.contains("+") ? "(" + stat + ")" : stat) + " / 100)" : "")
						+ (overbloom ? " x (1 + Overbloom / 100)" : "") + (dye && !luck ? ". Magic Find does not change " + these : "") + (luck ? ". A real drop fills in its Magic Find." : "");
		int height = 23 + rows * 18 + ui.height(help, w - 16);
		ui.card(x, y, w, height);
		ui.text("Stats just for this item", x + 8, y + 6, Theme.ACCENT);
		int at = y + 19;

		if (luck) {
			number(screen, ui, item.id(), stat, own.magicFind, Calculator.MAX_STAT, x, at, w, v -> own.magicFind = v);
			at += 18;
		}

		if (overbloom) {
			number(screen, ui, item.id(), "Overbloom", own.overbloom, 2 * Calculator.MAX_STAT, x, at, w, v -> own.overbloom = v);
			at += 18;
		}

		if (dye) {
			ui.text("Vincent this year", x + 8, at + 4, w - 90, Theme.TEXT);

			for (int times = 1; times <= 3; times++) {
				if (ui.button("x" + times, x + w - 82 + (times - 1) * 25, at, 24, 15, own.vincent == times, "Vincent makes some dyes 2 or 3 times as likely every SkyBlock year")) {
					own.vincent = times;
					recalculated(screen);
				}
			}

			at += 18;
		}

		ui.paragraph(help, x + 8, at + 1, w - 16, Theme.FAINT);
		return height;
	}

	/** What raises the chance of every dye. */
	private int dyeItems(RngsScreen screen, Ui ui, int x, int y, int w) {
		Calculator calc = Calculator.get();
		int height = 23 + 5 * 18 + 10;
		ui.card(x, y, w, height);
		ui.text("Dye chance items, the same for every dye", x + 8, y + 6, w - 16, Theme.ACCENT);
		int at = y + 19;
		at = bonus(screen, ui, "Bucket of Dye", Calculator.BUCKET, calc.bucket, x, at, w, () -> calc.bucket = !calc.bucket);
		at = bonus(screen, ui, "Four-leaf Clover", Calculator.CLOVER, calc.clover, x, at, w, () -> calc.clover = !calc.clover);
		at = bonus(screen, ui, "Refractive Paint Palette", Calculator.PALETTE, calc.palette, x, at, w, () -> calc.palette = !calc.palette);
		number(screen, ui, "dyes", "Miracle Chance level", calc.miracle, 10, x, at, w, v -> calc.miracle = (int) Math.round(v));
		number(screen, ui, "dyes", "Other dye chance %", calc.other, Calculator.MAX_OTHER, x, at + 18, w, v -> calc.other = v);
		ui.text("Together +" + Calculator.number(Math.round(calc.dyeBonus() * 1000) / 1000.0) + "% dye chance", x + 8, at + 37, w - 16, Theme.FAINT);
		return height;
	}

	private void recalculated(RngsScreen screen) {
		unsaved = true;
		screen.preview.refresh();
	}

	private int bonus(RngsScreen screen, Ui ui, String name, double percent, boolean on, int x, int y, int w, Runnable change) {
		ui.text(name + " +" + Calculator.number(percent) + "%", x + 8, y + 4, w - 44, Theme.TEXT);

		if (ui.toggle(name, on, x + w - 32, y + 2)) {
			change.run();
			recalculated(screen);
		}

		return y + 18;
	}

	/**
	 * A slider with a field for exact numbers. The number counts while it is being typed.
	 *
	 * @param owner whose number it is, so that a field that is being edited never belongs to another item
	 */
	private void number(RngsScreen screen, Ui ui, String owner, String name, double value, double max, int x, int y, int w, DoubleConsumer change) {
		int label = Math.max(90, w * 45 / 100);
		ui.text(name, x + 8, y + 4, label - 12, Theme.TEXT);
		double moved = ui.slider(name + " slider", value, 0, max, 1, x + label, y + 2, w - label - 58);

		if (!Double.isNaN(moved)) {
			change.accept(moved);
			recalculated(screen);
		}

		ui.field(owner + "/" + name, Calculator.number(value), "0", x + w - 48, y, 40, 15, true, true, text -> {
			try {
				double typed = text.isBlank() ? 0 : Double.parseDouble(text.replaceAll("[%,+\\s]", ""));

				if (Double.isFinite(typed)) {
					change.accept(Math.max(0, Math.min(max, typed)));
					recalculated(screen);
				}
			} catch (NumberFormatException e) {
				// Not a number: the old value stays.
				return;
			}
		});
		ui.mark(name, x + w - 48, y, 40, 15);
	}

	private int details(RngsScreen screen, Ui ui, RngItem item, int x, int y, int w) {
		Config config = Config.get();
		ItemRule rule = config.rule(item);
		int at = y;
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
