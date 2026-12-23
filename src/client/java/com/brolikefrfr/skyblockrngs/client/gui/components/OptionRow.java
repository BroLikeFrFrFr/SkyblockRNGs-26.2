package com.brolikefrfr.skyblockrngs.client.gui.components;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.sound.Sounds;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.core.registries.BuiltInRegistries;

/** One line of a settings page: the label, the control that fits the option, and a reset arrow. */
public final class OptionRow {
	public static final int HEIGHT = 20;

	private OptionRow() {
	}

	/**
	 * @param target   where a change is stored
	 * @param resolved where the shown value comes from
	 * @param source   explains the value in the tooltip
	 */
	public static void draw(Ui ui, int x, int y, int w, Option option, Values target, Values resolved, String source, Runnable changed) {
		if (!ui.visible(y, HEIGHT)) {
			return;
		}

		if (ui.hover(x, y, w, HEIGHT)) {
			Shapes.roundRect(ui.g, x, y, w, HEIGHT, 4, Theme.HOVER);
		}

		int controlX = x + w * 43 / 100;
		int controlW = w - w * 43 / 100 - 22;
		boolean own = target.has(option);
		ui.tip(x, y, controlX - x - 4, HEIGHT, option.tip + " " + source);
		ui.text(option.label, x + 6, y + 6, controlX - x - 10, own ? Theme.TEXT : 0xFFD0D0DC);
		control(ui, controlX, y + 2, controlW, option, target, resolved, changed);

		if (own && ui.icon("\u21BA", "Reset " + option.label, x + w - 18, y + 3, 14, Theme.ACCENT)) {
			target.unset(option);
			changed.run();
		}
	}

	private static void control(Ui ui, int x, int y, int w, Option option, Values target, Values resolved, Runnable changed) {
		switch (option.type) {
			case TOGGLE -> {
				boolean on = resolved.on(option);

				if (ui.toggle(option.label, on, x + w - 24, y + 2)) {
					set(target, option, !on, changed);
				}
			}
			case NUMBER -> {
				double value = (Double) resolved.get(option);
				double next = ui.slider(option.label, value, option.min, option.max, option.step, x, y + 2, w - 54);

				if (!Double.isNaN(next)) {
					set(target, option, next, changed);
				}

				ui.field("n/" + option.id, option.max >= 1e9 ? coins(value) : number(value), "", x + w - 46, y, 46, 16, false, text -> {
					try {
						set(target, option, amount(text), changed);
					} catch (NumberFormatException e) {
						// Not a number: the old value stays.
						return;
					}
				});
			}
			case CHOICE -> ui.dropdown(option.label, resolved.str(option), option.choices, x, y, w, 16, v -> set(target, option, v, changed));
			case COLOR -> ColorPicker.swatch(ui, option.id, resolved.color(option), x + w - 74, y, 74, 16, v -> set(target, option, v, changed));
			case TEXT -> {
				if (option == StyleOptions.SOUND_ID) {
					sound(ui, x, y, w, option, target, resolved, changed);
				} else {
					ui.field(option.id, resolved.str(option), "", x, y, w, 16, true, v -> set(target, option, v, changed));
				}
			}
		}
	}

	private static void sound(Ui ui, int x, int y, int w, Option option, Values target, Values resolved, Runnable changed) {
		String current = resolved.str(option);
		List<String> choices = new ArrayList<>(Sounds.custom());
		choices.addAll(Sounds.SUGGESTED);

		if (ui.clicked(x, y, w - 20, 16)) {
			BuiltInRegistries.SOUND_EVENT.keySet().stream().map(Object::toString).sorted().filter(s -> !choices.contains(s)).forEach(choices::add);
			ui.choose(x, y + 17, w, choices, current, v -> set(target, option, v, changed));
		}

		Shapes.panel(ui.g, x, y, w - 20, 16, 4, Theme.FIELD, Theme.BORDER);
		ui.text(current.replace("minecraft:", ""), x + 5, y + 4, w - 30, Sounds.exists(current) ? Theme.TEXT : Theme.ERROR);

		if (ui.icon("\u25B6", "Play sound", x + w - 16, y, 16, Theme.ACCENT)) {
			Sounds.play(resolved);
		}
	}

	private static void set(Values target, Option option, Object value, Runnable changed) {
		target.set(option, value);
		changed.run();
	}

	/** 15000000 as "15M", as long as nothing is lost. */
	public static String coins(double value) {
		String text = Prices.format(value, false);
		return amount(text) == value ? text : number(value);
	}

	/** Reads 15000000, 15,000,000 and 15m. */
	public static double amount(String text) {
		String clean = text.strip().replace(",", "").toLowerCase(Locale.ROOT);
		int unit = clean.isEmpty() ? -1 : "kmb".indexOf(clean.charAt(clean.length() - 1));
		return unit < 0 ? Double.parseDouble(clean) : new BigDecimal(clean.substring(0, clean.length() - 1).strip()).movePointRight(3 * unit + 3).doubleValue();
	}

	public static String number(double value) {
		return value == Math.rint(value) ? String.format(Locale.ROOT, "%.0f", value) : String.format(Locale.ROOT, Math.abs(value) < 0.01 ? "%.7f" : "%.3f", value).replaceFirst("\\.?0+$", "");
	}
}
