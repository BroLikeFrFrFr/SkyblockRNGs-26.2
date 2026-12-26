package com.brolikefrfr.skyblockrngs.client.gui.pages;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.SectionPicker;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;

/** The player's own drops with statistics and export. Single drops can be deleted. */
public final class HistoryPage extends Page {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault());
	private static final int ROW = 24;
	private final SectionPicker section = new SectionPicker();
	/** By identity, because two drops can be equal. */
	private final Set<History.Entry> selected = Collections.newSetFromMap(new IdentityHashMap<>());
	private String query = "";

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
		int half = (w - 4) / 2;
		ui.field("Find a drop", query, "Find a drop...", x, at, half, 17, true, t -> query = t);
		int bx = x + half + 4;
		int bw = (x + w - bx - 6) / 3;

		if (ui.button("CSV", bx, at, bw, 17, false, "Saves the list for a spreadsheet.")) {
			export(screen, true);
		}

		if (ui.button("JSON", bx + bw + 3, at, bw, 17, false, "Saves the list as JSON.")) {
			export(screen, false);
		}

		if (ui.button("Clear", bx + 2 * (bw + 3), at, bw, 17, false, "Deletes the whole history.") && history.totalDrops() > 0) {
			ui.confirm("Delete all " + history.totalDrops() + " saved drops? A backup file is kept.", "Delete", () -> {
				history.clear();
				selected.clear();
			});
		}

		at += 20;
		section.draw(ui, "History", x, at, w, 16);
		at += 21;
		String text = query.toLowerCase(Locale.ROOT).strip();
		List<History.Entry> shown = history.newest().stream().filter(e -> e.name().toLowerCase(Locale.ROOT).contains(text) && section.matches(e.item())).toList();

		if (shown.isEmpty()) {
			ui.text(history.totalDrops() == 0 ? "No drops yet. Previews are never counted." : "Nothing matches.", x + 4, at + 4, w - 8, Theme.MUTED);
			return at + 20 - y;
		}

		if (ui.icon(selected.isEmpty() ? "\u2610" : "\u2611", selected.isEmpty() ? "Select every drop listed" : "Clear the selected drops", x, at, 14, Theme.MUTED)) {
			if (selected.isEmpty()) {
				selected.addAll(shown);
			} else {
				selected.clear();
			}
		}

		if (selected.isEmpty()) {
			ui.text(shown.size() + (shown.size() == 1 ? " drop. " : " drops. ") + "The X on the right deletes one.", x + 18, at + 3, w - 20, Theme.MUTED);
		} else {
			ui.text(selected.size() + " selected", x + 18, at + 3, Theme.ACCENT);

			if (ui.button("Delete selected", x + w - 100, at, 100, 15)) {
				delete(ui, List.copyOf(selected));
			}
		}

		at += 19;

		for (History.Entry e : shown) {
			if (ui.visible(at, ROW)) {
				row(screen, ui, e, x, at, w);
			}

			at += ROW;
		}

		return at - y;
	}

	private void row(RngsScreen screen, Ui ui, History.Entry e, int x, int y, int w) {
		boolean chosen = selected.contains(e);
		ui.card(x, y, w, ROW - 2);

		if (ui.icon(chosen ? "\u2611" : "\u2610", "Select this " + e.name(), x + 1, y + 4, 14, chosen ? Theme.ACCENT : Theme.FAINT) && !selected.remove(e)) {
			selected.add(e);
		}

		ui.item(e.item() == null ? ItemStacks.named(e.name()) : ItemStacks.of(e.item()), x + 18, y + 3, 1);
		int textW = w - 38 - 146;
		ui.text(e.name() + (e.quantity() > 1 ? " x" + e.quantity() : ""), x + 38, y + 3, textW, e.item() == null ? Theme.TEXT : 0xFF000000 | e.item().rarityColor());
		ui.text(TIME.format(Instant.ofEpochMilli(e.time())) + (e.lootshare() ? " - loot share" : ""), x + 38, y + 13, textW, Theme.FAINT);
		ui.text(e.price() == null ? "" : Prices.format(e.price(), false) + " coins", x + w - 136, y + 7, 94, Theme.WARNING);

		if (ui.icon("\u25B6", "Watch again", x + w - 38, y + 3, 16, Theme.MUTED)) {
			screen.playOnScreen(e.replay(), null);
		}

		if (ui.icon("\u2715", "Delete this " + e.name(), x + w - 19, y + 3, 16, Theme.MUTED)) {
			delete(ui, List.of(e));
		}
	}

	private void delete(Ui ui, List<History.Entry> entries) {
		String what = entries.size() == 1 ? entries.getFirst().name() : entries.size() + " drops";
		ui.confirm("Delete " + what + " from your history? This cannot be undone.", "Delete", () -> {
			History.INSTANCE.remove(entries);
			entries.forEach(selected::remove);
		});
	}

	private static void export(RngsScreen screen, boolean csv) {
		var file = History.INSTANCE.export(csv);
		screen.result(file == null ? "The file could not be saved." : null, "Saved config/skyblockrngs/" + (file == null ? "" : file.getFileName()));
	}
}
