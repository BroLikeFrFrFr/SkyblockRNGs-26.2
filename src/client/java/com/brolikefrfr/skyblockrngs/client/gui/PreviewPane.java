package com.brolikefrfr.skyblockrngs.client.gui;

import com.brolikefrfr.skyblockrngs.client.animation.Playback;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.sound.Sounds;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** The live preview. It uses exactly the same drawing code as a real drop. */
public final class PreviewPane {
	private static final long PAUSE_BETWEEN = 600;
	private RngItem item = Registry.find("warden_heart");
	private Playback playback;
	private boolean playing = true;
	private boolean loop = true;
	private boolean sound;
	private float speed = 1;
	private long restartAt;
	private boolean everyLine;

	public RngItem item() {
		return item;
	}

	public void show(RngItem next) {
		item = next;
		playback = null;
	}

	/** Rebuilds the reveal after a setting changed, at the same moment in time. */
	public void refresh() {
		if (playback != null) {
			float time = playback.time();
			playback = null;
			lastTime = time;
		}
	}

	private float lastTime;

	public void restart() {
		playback = null;
		lastTime = 0;
		playing = true;
	}

	public void toggle() {
		playing = !playing;
	}

	public boolean playing() {
		return playing;
	}

	/** @param k size of a menu pixel in interface pixels */
	void draw(GuiGraphicsExtractor graphics, Ui ui, Values style, int x, int y, int w, int h, float k) {
		Shapes.roundRect(graphics, x, y, w, h, 5, 0xFF0B0B0F);
		advance(style);
		ui.clip(x, y, w, h);
		render(graphics, x * k, y * k, w * k, h * k);
		ui.unclip();
	}

	/** Without a background, in the size of a real drop. */
	void drawFullscreen(GuiGraphicsExtractor graphics, Values style, int width, int height) {
		advance(style);
		render(graphics, 0, 0, width, height);
		graphics.nextStratum();
	}

	private void render(GuiGraphicsExtractor graphics, float x, float y, float w, float h) {
		graphics.pose().pushMatrix();
		graphics.pose().identity();
		Shapes.square = false;
		playback.draw(graphics, x, y, w, h);
		Shapes.square = Theme.square;
		graphics.pose().popMatrix();
	}

	private void advance(Values style) {
		long now = Util.getMillis();

		if (playback == null) {
			playback = new Playback(drop(), style.flatten(), 42).quick(Config.get());
			playback.seek(lastTime);
			lastTime = 0;
		}

		if (playing) {
			playback.advance(now, speed * Config.get().settings.num(Settings.SPEED), () -> {
				if (sound && !Config.get().settings.on(Settings.MUTE_TESTS)) {
					Sounds.play(playback.style);
				}
			});

			if (!playback.finished()) {
				restartAt = now + PAUSE_BETWEEN;
			} else if (loop && now >= restartAt) {
				playback.seek(0);
			} else if (!loop) {
				playing = false;
			}
		} else {
			playback.hold();
		}
	}

	/** While text is being styled, every line of it has to be seen. */
	void everyLine(boolean on) {
		if (on != everyLine) {
			everyLine = on;
			refresh();
		}
	}

	/** What is shown: the item with its own stats from the Items page. */
	Drop drop() {
		return Calculator.get().preview(item, everyLine);
	}

	/** Play, restart, loop, sound and speed. */
	int controls(Ui ui, int x, int y, int w) {
		if (ui.icon(playing ? "\u23F8" : "\u25B6", playing ? "Pause preview" : "Play preview", x, y, 16, Theme.ACCENT)) {
			if (!playing && playback != null && playback.finished()) {
				playback.seek(0);
			}

			toggle();
		}

		if (ui.icon("\u21BB", "Restart preview", x + 18, y, 16, Theme.MUTED)) {
			restart();
		}

		if (ui.icon("\u221E", loop ? "Stop looping" : "Loop preview", x + 36, y, 16, loop ? Theme.ACCENT : Theme.FAINT)) {
			loop = !loop;
		}

		if (ui.icon("\u266A", sound ? "Mute preview" : "Unmute preview", x + 54, y, 16, sound ? Theme.ACCENT : Theme.FAINT)) {
			sound = !sound;
		}

		ui.dropdown("Preview speed", number(speed), java.util.List.of("0.25x", "0.5x", "0.75x", "1x", "1.25x", "1.5x", "2x"), x + w - 44, y, 44, 16,
				v -> speed = Float.parseFloat(v.replace("x", "")));
		return 20;
	}

	private static String number(float value) {
		return ("" + value).replaceFirst("\\.0$", "") + "x";
	}

	void scrubber(Ui ui, int x, int y, int w) {
		if (playback == null) {
			return;
		}

		float total = playback.motion.duration();
		double next = ui.slider("Timeline", playback.time(), 0, total, 1, x + 2, y, w - 4);

		if (!Double.isNaN(next)) {
			playing = false;
			playback.seek((float) next);
		}

		ui.text(Math.round(playback.time() / playback.rate()) + " / " + Math.round(total / playback.rate()) + " ms", x, y + 14, Theme.MUTED);
	}

	public float progress() {
		return playback == null ? 0 : playback.time() / playback.motion.duration();
	}

	public void seekTo(float progress) {
		if (playback != null) {
			playing = false;
			playback.seek(playback.motion.duration() * progress);
		}
	}
}
