package com.brolikefrfr.skyblockrngs.client.gui.components;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.util.Colors;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.Minecraft;

/** Colour popup with hue, saturation, brightness, opacity, HEX and RGB. */
public final class ColorPicker {
	private static final int BOX = 96;
	private static final List<Integer> RECENT = new ArrayList<>();
	/** Suggested colours; right after them come the ones used recently. */
	private static final int[] FAVOURITES = {0xFFFFFFFF, 0xFFFFAA00, 0xFFFF55FF, 0xFFAA00AA, 0xFF5555FF, 0xFF55FF55, 0xFF55FFFF, 0xFFFF5555, 0xFFE79BFF};

	private float hue;
	private float saturation;
	private float value;
	private int alpha;
	private final IntConsumer changed;

	private ColorPicker(int argb, IntConsumer changed) {
		this.changed = changed;
		load(argb);
	}

	/** Draws a colour button that opens the picker. */
	public static void swatch(Ui ui, String id, int argb, int x, int y, int w, int h, IntConsumer changed) {
		Shapes.panel(ui.g, x, y, w, h, 4, argb, ui.hover(x, y, w, h) ? Theme.ACCENT : 0xFF55556A);
		String text = String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
		ui.centered(text, x, y + (h - 8) / 2, w, Colors.luminance(argb) > 0.55f ? 0xFF101014 : 0xFFFFFFFF);

		if (ui.clicked(x, y, w, h)) {
			ColorPicker picker = new ColorPicker(argb, changed);
			ui.popup(x + w - 214, y + h + 2, 214, 164, picker::draw);
		}
	}

	private void load(int argb) {
		float[] hsv = Colors.toHsv(argb);
		hue = hsv[1] > 0 && hsv[2] > 0 ? hsv[0] : hue;
		saturation = hsv[1];
		value = hsv[2];
		alpha = argb >>> 24;
	}

	private int argb() {
		return alpha << 24 | Colors.hsv(hue, saturation, value) & 0xFFFFFF;
	}

	private void apply() {
		changed.accept(argb());
	}

	private void use(int argb) {
		load(argb);
		remember(argb);
		apply();
	}

	private static void remember(int argb) {
		RECENT.remove((Integer) argb);
		RECENT.addFirst(argb);

		if (RECENT.size() > 9) {
			RECENT.removeLast();
		}
	}

	private void draw(Ui ui, Ui.Rect area) {
		int x = area.x() + 8;
		int y = area.y() + 8;

		for (int i = 0; i < BOX / 2; i++) {
			ui.g.fillGradient(x + i * 2, y, x + i * 2 + 2, y + BOX, 0xFF000000 | Colors.hsv(hue, i * 2f / BOX, 1), 0xFF000000);
		}

		for (int i = 0; i < BOX / 2; i++) {
			ui.g.fill(x + BOX + 6, y + i * 2, x + BOX + 16, y + i * 2 + 2, 0xFF000000 | Colors.hsv(i * 2f / BOX, 1, 1));
		}

		ui.g.fillGradient(x + BOX + 22, y, x + BOX + 32, y + BOX, 0xFF000000 | argb(), Theme.HOVER);
		boolean changing = false;

		if (ui.drag("picker box", x, y, BOX, BOX)) {
			saturation = clamp((ui.mouseX - x) / (float) (BOX - 1));
			value = 1 - clamp((ui.mouseY - y) / (float) (BOX - 1));
			changing = true;
		} else if (ui.drag("picker hue", x + BOX + 6, y, 10, BOX)) {
			hue = Math.min(0.999f, clamp((ui.mouseY - y) / (float) (BOX - 1)));
			changing = true;
		} else if (ui.drag("picker alpha", x + BOX + 22, y, 10, BOX)) {
			alpha = Math.round((1 - clamp((ui.mouseY - y) / (float) (BOX - 1))) * 255);
			changing = true;
		}

		if (changing) {
			apply();
		}

		int markX = x + Math.round(saturation * (BOX - 1));
		int markY = y + Math.round((1 - value) * (BOX - 1));
		Shapes.panel(ui.g, markX - 3, markY - 3, 7, 7, 3, argb(), 0xFFFFFFFF);
		ui.g.fill(x + BOX + 4, y + Math.round(hue * (BOX - 1)) - 1, x + BOX + 18, y + Math.round(hue * (BOX - 1)) + 1, 0xFFFFFFFF);
		int alphaY = y + Math.round((1 - alpha / 255f) * (BOX - 1));
		ui.g.fill(x + BOX + 20, alphaY - 1, x + BOX + 34, alphaY + 1, 0xFFFFFFFF);

		int right = x + BOX + 40;
		int w = area.w() - BOX - 56;
		ui.field("picker hex", String.format(Locale.ROOT, "#%08X", argb()), "", right, y, w, 15, false, text -> {
			Integer parsed = Option.parseColor(text);

			if (parsed != null) {
				use(parsed);
			}
		});

		for (int i = 0; i < 3; i++) {
			int shift = 16 - i * 8;
			ui.text("RGB".substring(i, i + 1), right, y + 23 + i * 18, Theme.MUTED);
			ui.field("picker " + i, "" + (argb() >> shift & 0xFF), "", right + 10, y + 19 + i * 18, w - 10, 15, false, text -> {
				if (text.strip().matches("\\d{1,3}")) {
					use(argb() & ~(0xFF << shift) | Math.min(255, Integer.parseInt(text.strip())) << shift);
				}
			});
		}

		var keyboard = Minecraft.getInstance().keyboardHandler;

		if (ui.button("Copy", right, y + 79, w / 2 - 1, 17)) {
			keyboard.setClipboard(String.format(Locale.ROOT, "#%08X", argb()));
		}

		if (ui.button("Paste", right + w / 2 + 1, y + 79, w / 2 - 1, 17)) {
			Integer parsed = Option.parseColor(keyboard.getClipboard());

			if (parsed != null) {
				use(parsed);
			}
		}

		row(ui, "Rarity colours", FAVOURITES, x, y + BOX + 6);
		row(ui, "Recent", RECENT.stream().mapToInt(Integer::intValue).toArray(), x, y + BOX + 28);

		if (!ui.held && !changing && !RECENT.contains(argb())) {
			remember(argb());
		}
	}

	private void row(Ui ui, String label, int[] colors, int x, int y) {
		ui.text(label, x, y + 4, Theme.MUTED);

		for (int i = 0; i < colors.length; i++) {
			int at = x + 74 + i * 14;
			Shapes.panel(ui.g, at, y + 2, 12, 12, 3, colors[i], ui.hover(at, y + 2, 12, 12) ? 0xFFFFFFFF : 0xFF55556A);

			if (ui.clicked(at, y + 2, 12, 12)) {
				use(colors[i]);
				return;
			}
		}
	}

	private static float clamp(float t) {
		return Math.max(0, Math.min(1, t));
	}
}
