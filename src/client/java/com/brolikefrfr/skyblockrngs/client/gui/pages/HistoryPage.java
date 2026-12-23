package com.brolikefrfr.skyblockrngs.client.gui.pages;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;

/** The player's own drops with statistics and export. */
public final class HistoryPage extends Page {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
	private static final int ROW = 24;
	private String query = "";
	private String category = "All categories";

	@Override
	public String title() {
		return "Drop History";
	}

	@Override
	public boolean wantsPreview() {
		return false;
	}

	@Override
	public int draw(RngsScreen screen, Ui ui, int x, int y, int w) {
		History history = History.INSTANCE;
		History.Entry best = history.best();
		ui.card(x, y, w, 34);
		ui.text(history.totalDrops() + " drops, " + history.today() + " today", x + 7, y + 6, w / 2 - 10, Theme.TEXT);
		ui.text("Known value " + Prices.format(history.totalValue(), false), x + 7, y + 19, w / 2 - 10, Theme.MUTED);
		ui.text("Most common: " + (history.mostCommon() == null ? "none yet" : history.mostCommon()), x + w / 2, y + 6, w / 2 - 6, Theme.MUTED);
		ui.text("Most valuable: " + (best == null ? "not known" : best.name()), x + w / 2, y + 19, w / 2 - 6, Theme.MUTED);
		int at = y + 40;
		int part = (w - 12) / 5;
		ui.field("Find a drop", query, "Find a drop...", x, at, part * 2 - 20, 17, true, t -> query = t);
		List<String> categories = new ArrayList<>(List.of("All categories"));
		Category.ALL.forEach(c -> categories.add(c.name()));
		ui.dropdown("History category", category, categories, x + part * 2 - 16, at, part + 4, 17, v -> category = v);
		int bx = x + part * 3 - 8;
		int bw = (x + w - bx - 6) / 3;

		if (ui.button("CSV", bx, at, bw, 17, false, "Saves the list for a spreadsheet.")) {
			export(screen, true);
		}

		if (ui.button("JSON", bx + bw + 3, at, bw, 17, false, "Saves the list as JSON.")) {
			export(screen, false);
		}

		if (ui.button("Clear", bx + 2 * (bw + 3), at, bw, 17) && history.totalDrops() > 0) {
			ui.confirm("Delete all " + history.totalDrops() + " saved drops? A backup file is kept.", "Delete", history::clear);
		}

		at += 23;
		String text = query.toLowerCase(Locale.ROOT).strip();
		List<History.Entry> shown = history.newest().stream().filter(e -> e.name().toLowerCase(Locale.ROOT).contains(text))
				.filter(e -> category.equals("All categories") || e.category() != null && Category.byId(e.category()) != null && Category.byId(e.category()).name().equals(category))
				.toList();

		if (shown.isEmpty()) {
			ui.text(history.totalDrops() == 0 ? "No drops yet. Previews are never counted." : "Nothing matches.", x + 4, at + 4, w - 8, Theme.MUTED);
			return at + 20 - y;
		}

		for (History.Entry e : shown) {
			if (ui.visible(at, ROW)) {
				ui.card(x, at, w, ROW - 2);
				ui.item(e.item() == null ? ItemStacks.unknown() : ItemStacks.of(e.item()), x + 4, at + 3, 1);
				ui.text(e.name() + (e.quantity() > 1 ? " x" + e.quantity() : ""), x + 25, at + 3, w - 150, e.item() == null ? Theme.TEXT : 0xFF000000 | e.item().rarityColor());
				ui.text(TIME.format(Instant.ofEpochMilli(e.time())) + (e.lootshare() ? " - loot share" : ""),
						x + 25, at + 13, w - 150, Theme.FAINT);
				ui.text(e.price() == null ? "" : Prices.format(e.price(), false) + " coins", x + w - 118, at + 7, 94, Theme.WARNING);

				if (ui.icon("\u25B6", "Watch again", x + w - 20, at + 3, 16, Theme.MUTED)) {
					screen.playOnScreen(e.replay(), null);
					return at - y;
				}
			}

			at += ROW;
		}

		return at - y;
	}

	private static void export(RngsScreen screen, boolean csv) {
		var file = History.INSTANCE.export(csv);
		screen.result(file == null ? "The file could not be saved." : null, "Saved config/skyblockrngs/" + (file == null ? "" : file.getFileName()));
	}
}
