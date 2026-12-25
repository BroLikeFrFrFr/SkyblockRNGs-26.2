package com.brolikefrfr.skyblockrngs.client.gui.pages;

import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.gui.Calculator;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;

/** Built-in and saved styles. */
public final class PresetsPage extends Page {
	private String name = "";

	@Override
	public String title() {
		return "Presets";
	}

	@Override
	public int draw(RngsScreen screen, Ui ui, int x, int y, int w) {
		Config config = Config.get();
		var keyboard = screen.client().keyboardHandler;
		int at = y;
		ui.card(x, at, w, 46);
		ui.field("Preset name", name, "Name for the current style", x + 5, at + 5, w - 74, 17, true, t -> name = t);

		if (ui.button("Save as", x + w - 65, at + 5, 60, 17, true, "Saves the current style for all drops as a new preset.")) {
			String error = Presets.save(name, config.globalStyle());
			screen.result(error, "Preset saved.");

			if (error == null) {
				config.preset = Presets.get(name.strip());
				config.preset = config.preset == null ? Presets.DEFAULT : config.preset;
				config.style.clear();
				name = "";
				screen.changed();
			}
		}

		if (ui.button("Import from clipboard", x + 5, at + 25, w - 10, 16, false, "Reads a share code or preset file text that you copied.")) {
			String error = Presets.importText(keyboard.getClipboard());
			screen.result(error, "Imported " + Presets.lastImported() + ".");
		}

		at += 52;

		for (String preset : Presets.names()) {
			boolean builtIn = Presets.isBuiltIn(preset);
			boolean active = preset.equals(config.preset);
			ui.card(x, at, w, 36);
			ui.text(preset, x + 7, at + 5, w - 80, active ? Theme.ACCENT : Theme.TEXT);
			ui.text(active ? config.style.isEmpty() ? "Active" : "Active, changed" : builtIn ? "Built in" : "Yours", x + w - 78, at + 5, 74, Theme.FAINT);
			int count = builtIn ? 4 : 6;
			int bw = (w - 10 - (count - 1) * 3) / count;
			int bx = x + 5;

			if (ui.button("Use", bx, at + 17, bw, 15, false, "Use " + preset + " for all drops.")) {
				screen.usePreset(preset);
			}

			ui.mark("Use " + preset, bx, at + 17, bw, 15);

			if (ui.button("View", bx += bw + 3, at + 17, bw, 15, false, "Plays it on the real screen.")) {
				screen.playOnScreen(Calculator.test(screen.preview.item()), Presets.values(preset));
				return at - y;
			}

			if (ui.button("Copy", bx += bw + 3, at + 17, bw, 15, false, "Makes a copy that you can change.")) {
				String copy = Presets.freeName(preset);
				screen.result(Presets.save(copy, Presets.values(preset)), "Created " + copy + ".");
			}

			if (ui.button("Share", bx += bw + 3, at + 17, bw, 15, false, "Copies a code to the clipboard. It holds only the style.")) {
				keyboard.setClipboard(Presets.share(preset));
				screen.say("Share code copied.", Theme.SUCCESS);
			}

			if (!builtIn) {
				if (ui.button("Name", bx += bw + 3, at + 17, bw, 15, false, "Renames it to the text in the field at the top.")) {
					String error = Presets.rename(preset, name);

					if (error == null && active) {
						config.preset = Presets.names().getLast();
						screen.changed();
					}

					screen.result(error, "Renamed.");
				}

				if (ui.button("Delete", bx + bw + 3, at + 17, bw, 15)) {
					ui.confirm("Delete the preset " + preset + "? This cannot be undone.", "Delete", () -> {
						Presets.delete(preset);

						if (active) {
							config.preset = Presets.DEFAULT;
							screen.changed();
						}

						screen.say("Deleted " + preset + ".", Theme.MUTED);
					});
				}
			}

			at += 40;
		}

		return at - y;
	}
}
