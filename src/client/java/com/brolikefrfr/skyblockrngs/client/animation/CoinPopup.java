package com.brolikefrfr.skyblockrngs.client.animation;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.rendering.text.TextLine;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The value of a drop as plain text after the reveal, in the colours of the name. */
public final class CoinPopup {
	private static final float FADE = 200;
	/** Length while more drops are waiting. */
	private static final float SHORT = 900;

	public final Drop drop;
	public final String text;
	private final Values style;
	private final float length;
	private TextLine line;
	private long lastTick = -1;
	private float time;

	private CoinPopup(Drop drop, Values style, String text, float length) {
		this.drop = drop;
		this.style = style;
		this.text = text;
		this.length = length;
	}

	/** @return null when it is turned off, the value is not known or the player did not get the drop */
	public static CoinPopup after(Playback playback, boolean more) {
		Values settings = Config.get().settings;
		String text = settings.on(Settings.COINS) && !playback.drop.deleted() ? Placeholders.fill("{price} coins", playback.drop, "") : null;
		float length = settings.num(Settings.COINS_TIME);
		return text == null ? null : new CoinPopup(playback.drop, playback.style, text, more ? Math.min(SHORT, length) : length);
	}

	public void advance(long now) {
		time += lastTick < 0 ? 0 : Math.max(0, Math.min(Playback.MAX_STEP, now - lastTick));
		lastTick = now;
	}

	public void seek(float newTime) {
		time = newTime;
		lastTick = -1;
	}

	public boolean finished() {
		return time >= length;
	}

	/** The pose must not be transformed. */
	public void draw(GuiGraphicsExtractor graphics, Font font, float pixel, int width, int height) {
		if (line == null) {
			line = new TextLine(StyleOptions.text("name"), style, drop, text, font);
		}

		Values settings = Config.get().settings;
		float alpha = Math.max(0, Math.min(1, Math.min(time, length - time) / FADE));

		if (alpha < 0.02f) {
			return;
		}

		float unit = height / Playback.HEIGHT * settings.num(Settings.COINS_SIZE);
		float letter = Math.max(1, Math.round(2.4f * unit / pixel)) * pixel;
		letter = Math.min(letter, width * 0.9f / line.letterWidth());
		graphics.nextStratum();
		line.plain(graphics, font, width / 2f, height * (0.5f + settings.num(Settings.COINS_Y)), letter, time, alpha);
	}
}
