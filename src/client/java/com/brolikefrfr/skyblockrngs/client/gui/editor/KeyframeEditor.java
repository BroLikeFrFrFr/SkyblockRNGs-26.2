package com.brolikefrfr.skyblockrngs.client.gui.editor;

import com.brolikefrfr.skyblockrngs.client.animation.easing.Easing;
import com.brolikefrfr.skyblockrngs.client.animation.keyframes.Keyframes;
import com.brolikefrfr.skyblockrngs.client.animation.keyframes.Keyframes.Keyframe;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

/** A timeline of keyframes with sliders for the selected one. */
public final class KeyframeEditor {
	public static final int HEIGHT = 226;
	private int selected;

	public void draw(RngsScreen screen, Ui ui, int x, int y, int w) {
		Keyframes keyframes = Keyframes.parse(screen.scope().resolved().str(StyleOptions.KEYFRAME_DATA));
		selected = Math.max(0, Math.min(keyframes.frames.size() - 1, selected));
		Shapes.panel(ui.g, x, y + 4, w, 18, 4, Theme.FIELD, Theme.BORDER);
		int track = w - 16;
		int now = x + 8 + Math.round(track * screen.preview.progress());
		ui.g.fill(now, y + 5, now + 1, y + 21, Theme.SUCCESS);

		for (int i = 0; i < keyframes.frames.size(); i++) {
			Keyframe frame = keyframes.frames.get(i);
			int at = x + 8 + Math.round(track * frame.at());
			ui.text("\u25C6", at - 3, y + 9, i == selected ? Theme.ACCENT : Theme.MUTED);

			if (ui.drag("keyframe " + i, at - 5, y + 4, 11, 18)) {
				selected = i;
				float moved = Easing.clamp01((ui.mouseX - x - 8) / (float) track);
				// Keyframes cannot pass each other, so the selection stays on the one being dragged.
				float least = i == 0 ? 0 : keyframes.frames.get(i - 1).at();
				float most = i == keyframes.frames.size() - 1 ? 1 : keyframes.frames.get(i + 1).at();
				moved = Math.max(least, Math.min(most, moved));

				if (Math.abs(moved - frame.at()) > 0.001f) {
					keyframes.frames.set(i, new Keyframe(moved, frame.values(), frame.easing()));
					store(screen, keyframes);
				}

				screen.preview.seekTo(moved);
			}
		}

		int bw = (w - 9) / 4;

		if (ui.button("Add", x, y + 27, bw, 16, false, "Adds a keyframe at the green line.") && !keyframes.full()) {
			float at = screen.preview.progress();
			Keyframe added = new Keyframe(at, keyframes.at(at), "Sine in out");
			insert(screen, keyframes, added);
		}

		Keyframe current = keyframes.frames.get(selected);

		if (ui.button("Duplicate", x + bw + 3, y + 27, bw, 16) && !keyframes.full()) {
			insert(screen, keyframes, new Keyframe(Math.min(1, current.at() + 0.05f), current.values(), current.easing()));
		}

		if (ui.button("Remove", x + 2 * (bw + 3), y + 27, bw, 16) && keyframes.frames.size() > 1) {
			keyframes.frames.remove(selected);
			store(screen, keyframes);
			return;
		}

		if (ui.button("Start over", x + 3 * (bw + 3), y + 27, bw, 16)) {
			screen.scope().target().unset(StyleOptions.KEYFRAME_DATA);
			screen.changed();
			return;
		}

		ui.text("At " + Math.round(current.at() * 100) + "%, then", x, y + 52, Theme.MUTED);
		int index = selected;
		ui.dropdown("Keyframe easing", current.easing(), StyleOptions.EASINGS, x + w * 43 / 100, y + 48, w * 57 / 100, 16, v -> {
			keyframes.frames.set(index, new Keyframe(current.at(), current.values(), v));
			store(screen, keyframes);
		});

		for (int i = 0; i < Keyframes.PROPERTIES.size(); i++) {
			int property = i;
			int rowY = y + 70 + i * 21;
			boolean fraction = i == 0 || i == 6;
			ui.text(Keyframes.PROPERTIES.get(i), x, rowY + 3, Theme.TEXT);
			float value = current.values()[i];
			// Sliders cover the useful range; larger numbers can be typed.
			double limit = i >= 3 && i <= 5 ? 720 : Keyframes.max(i);
			double next = ui.slider("Keyframe " + Keyframes.PROPERTIES.get(i), value, Math.max(-limit, Keyframes.min(i)), limit, fraction ? 0.01 : 1,
					x + w * 28 / 100, rowY, w * 72 / 100 - 56);

			if (!Double.isNaN(next)) {
				keyframes.frames.set(selected, current.with(i, (float) next));
				store(screen, keyframes);
			}

			ui.field("keyframe value " + i, OptionRow.number(value), "", x + w - 46, rowY - 2, 46, 16, false, text -> {
				try {
					keyframes.frames.set(index, current.with(property, Float.parseFloat(text.strip())));
					store(screen, keyframes);
				} catch (NumberFormatException e) {
					return;
				}
			});
		}
	}

	private void insert(RngsScreen screen, Keyframes keyframes, Keyframe added) {
		keyframes.frames.add(added);
		keyframes.sort();
		selected = keyframes.frames.indexOf(added);
		store(screen, keyframes);
	}

	private static void store(RngsScreen screen, Keyframes keyframes) {
		screen.scope().target().set(StyleOptions.KEYFRAME_DATA, keyframes.toString());
		screen.changed();
	}
}
