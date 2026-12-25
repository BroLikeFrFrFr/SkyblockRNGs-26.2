package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.List;
import java.util.Locale;

import com.brolikefrfr.skyblockrngs.client.gui.components.SectionPicker;
import com.brolikefrfr.skyblockrngs.client.history.Checklist;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.util.Colors;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.screens.Screen;

/** Every item with how often it dropped, or with a box to check off once the player has it. */
public final class ChecklistScreen extends UiScreen {
	private static final int ROW = 25;

	private final boolean unique;
	private final SectionPicker section = new SectionPicker();
	private String query = "";

	/** @param unique check boxes instead of numbers */
	public ChecklistScreen(Screen parent, boolean unique) {
		super(unique ? "Unique checklist" : "Checklist", parent);
		this.unique = unique;
	}

	public boolean unique() {
		return unique;
	}

	@Override
	protected void draw(int screenW, int screenH) {
		int x = screenW * 3 / 100;
		int y = screenH * 4 / 100;
		int w = screenW * 94 / 100;
		int h = screenH * 92 / 100;
		Shapes.window(ui.g, x, y, w, h, 8, Theme.BACKGROUND, Theme.BORDER);
		ui.big(title.getString(), x + 10, y + 9, 1.3f, Theme.TEXT);
		int right = x + w - 24;

		if (ui.icon("\u2715", "Close", right, y + 8, 16, Theme.MUTED)) {
			onClose();
		}

		section.draw(ui, "Checklist", right -= 246, y + 7, 240, 18);
		ui.field("Find an item", query, "Find an item...", right - 136, y + 7, 130, 18, true, t -> query = t);

		String text = query.toLowerCase(Locale.ROOT).strip();
		List<RngItem> items = Registry.all().stream()
				.filter(i -> section.matches(i) && (text.isEmpty() || (i.name() + " " + i.id()).toLowerCase(Locale.ROOT).contains(text))).toList();
		int top = y + 32;
		int bottom = y + h - 22;
		int inner = w - 24;
		int columns = Math.max(1, inner / 165);
		int cell = inner / columns;
		int offset = ui.scrollArea("checklist", x + 8, top, w - 16, bottom - top, (items.size() + columns - 1) / columns * ROW);
		ui.clip(x + 8, top, w - 16, bottom - top);

		for (int i = 0; i < items.size(); i++) {
			int cy = top - offset + i / columns * ROW;

			if (ui.visible(cy, ROW)) {
				cell(items.get(i), x + 8 + i % columns * cell, cy, cell - 3);
			}
		}

		if (items.isEmpty()) {
			ui.text("Nothing found.", x + 12, top + 6, Theme.MUTED);
		}

		ui.unclip();
		footer(x + 10, y + h - 17, w - 20);
	}

	private void footer(int x, int y, int w) {
		Checklist list = Checklist.INSTANCE;

		if (unique) {
			String label = "Check automatically";

			if (ui.toggle(label, list.automatic(), x, y)) {
				list.automatic(!list.automatic());
			}

			ui.text(label + " when the mod sees you get an item", x + 30, y + 2, w - 30, Theme.MUTED);
			ui.tip(x, y, 24, 12, "Turning this on also checks everything the mod has already seen you get.");
		} else {
			ui.text(list.kinds() + " of " + Registry.all().size() + " items dropped, " + list.total() + " in total", x, y + 2, w, Theme.MUTED);
		}
	}

	/** Dark rarities such as Epic get a little lighter, because the rows of some styles are not dark. */
	private static int nameColor(int rarity) {
		return Colors.mix(0xFF000000 | rarity, 0xFFFFFFFF, Math.max(0, 0.5f - Colors.luminance(rarity)) * 1.6f);
	}

	private void cell(RngItem item, int x, int y, int w) {
		Checklist list = Checklist.INSTANCE;

		// Before drawing, so that the box changes in this very frame.
		if (unique && ui.clicked(x, y, w, ROW - 2)) {
			list.toggle(item);
		}

		int count = unique ? 0 : list.count(item);
		boolean done = unique ? list.checked(item) : count > 0;
		boolean over = unique && ui.hover(x, y, w, ROW - 2);
		Shapes.roundRect(ui.g, x, y, w, ROW - 2, 4, over ? Theme.HOVER : done ? Theme.SELECTED : Theme.PANEL);
		ui.item(ItemStacks.of(item), x + 3, y + 3, 1);
		int side = unique ? 14 : ui.font.width("" + count) * 13 / 10;
		int textW = w - 23 - side - 12;
		ui.text(item.name(), x + 23, y + 3, textW, nameColor(item.rarityColor()));
		ui.text(item.chanceText(), x + 23, y + 13, textW, Theme.MUTED);
		ui.mark((unique ? "check " : "count ") + item.id(), x, y, w, ROW - 2);

		if (!unique) {
			ui.big("" + count, x + w - side - 6, y + 7, 1.3f, done ? Theme.ACCENT : Theme.FAINT);
			return;
		}

		ui.checkbox(done, x + w - side - 6, y + 4);
	}
}
