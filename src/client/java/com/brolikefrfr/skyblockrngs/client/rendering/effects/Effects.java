package com.brolikefrfr.skyblockrngs.client.rendering.effects;

import com.brolikefrfr.skyblockrngs.client.animation.easing.Easing;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.util.Colors;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Everything behind the item: background, glow, rays and the impact ring. */
public final class Effects {
	private Effects() {
	}

	/** Drawn over the whole area, not attached to the item. */
	public static void screen(GuiGraphicsExtractor graphics, Values style, float x, float y, float width, float height, int accent, float opacity) {
		float dim = style.num(StyleOptions.DIM);

		if (dim > 0) {
			graphics.fill((int) x, (int) y, (int) Math.ceil(x + width), (int) Math.ceil(y + height), Colors.alpha(0, dim * opacity));
		}

		if (style.str(StyleOptions.BACKGROUND).equals("Vignette")) {
			int color = Colors.mix(style.color(StyleOptions.BACKGROUND_COLOR), accent, 0.12f);
			Fx.VIGNETTE.draw(graphics, x + width / 2, y + height / 2, width, height, 0, Colors.alpha(color, style.num(StyleOptions.BACKGROUND_OPACITY) * opacity));
		}
	}

	public static void panel(GuiGraphicsExtractor graphics, Values style, float x, float y, float unit, int accent, float opacity) {
		float width = style.num(StyleOptions.BACKGROUND_WIDTH) * unit;
		float height = style.num(StyleOptions.BACKGROUND_HEIGHT) * unit;
		float strength = style.num(StyleOptions.BACKGROUND_OPACITY) * opacity;
		int color = Colors.alpha(style.color(StyleOptions.BACKGROUND_COLOR), strength);
		int left = Math.round(x - width / 2);
		int top = Math.round(y - height * 0.36f);

		switch (style.str(StyleOptions.BACKGROUND)) {
			case "Soft shadow" -> Fx.GLOW.draw(graphics, x, y + height * 0.14f, width * 1.8f, height * 1.8f, 0, color);
			case "Rounded rectangle" -> {
				if (style.on(StyleOptions.BACKGROUND_ACCENT)) {
					Shapes.roundRect(graphics, left - 1, top - 1, Math.round(width) + 2, Math.round(height) + 2, 7, Colors.alpha(accent, strength));
				}

				Shapes.roundRect(graphics, left, top, Math.round(width), Math.round(height), 6, color);
			}
			case "Gradient" -> graphics.fillGradient(left, top, left + Math.round(width), top + Math.round(height), color, Colors.alpha(accent, strength * 0.35f));
			default -> {
			}
		}
	}

	public static void glow(GuiGraphicsExtractor graphics, Values style, float time, float x, float y, float size, int color, float opacity) {
		if (!style.on(StyleOptions.GLOW) || opacity <= 0) {
			return;
		}

		float pulse = 1 + (float) Math.sin(time / style.num(StyleOptions.GLOW_PULSE_TIME) * Math.PI * 2) * style.num(StyleOptions.GLOW_PULSE);
		float diameter = size * style.num(StyleOptions.GLOW_RADIUS) * (0.9f + 0.1f * pulse);
		float strength = Easing.clamp01(style.num(StyleOptions.GLOW_INTENSITY) * pulse) * opacity;
		Fx.GLOW.draw(graphics, x, y, diameter * 1.35f, diameter * 1.35f, 0, Colors.alpha(color, strength * 0.6f));
		Fx.GLOW.draw(graphics, x, y, diameter * 0.8f, diameter * 0.8f, 0, Colors.alpha(Colors.mix(color, 0xFFFFFF, 0.25f), strength * 0.7f));
	}

	public static void rays(GuiGraphicsExtractor graphics, Values style, float time, float x, float y, float size, int color, float opacity, long seed) {
		if (!style.on(StyleOptions.RAYS) || opacity <= 0) {
			return;
		}

		int count = style.integer(StyleOptions.RAY_COUNT);
		float turn = time / 1000 * style.num(StyleOptions.RAY_SPEED);

		for (int i = 0; i < count; i++) {
			float vary = 0.75f + 0.25f * (float) Math.sin(time / 420 + i * 2.4f);
			float length = size * style.num(StyleOptions.RAY_LENGTH) * vary;
			float angle = i * 360f / count + turn;
			double rad = Math.toRadians(angle);
			Fx.RAY.draw(graphics, x + (float) Math.sin(rad) * length / 2, y - (float) Math.cos(rad) * length / 2, length * 0.42f, length, angle,
					Colors.alpha(color, style.num(StyleOptions.RAY_OPACITY) * vary * opacity));
		}
	}

	public static void ring(GuiGraphicsExtractor graphics, Values style, float sinceImpact, float x, float y, float size, int color, float opacity) {
		float t = Easing.progress(sinceImpact, 0, 620);

		if (!style.on(StyleOptions.RING) || sinceImpact < 0 || t >= 1) {
			return;
		}

		float diameter = size * (0.5f + 2.3f * Easing.ease("Quartic out", t));
		Fx.RING.draw(graphics, x, y, diameter, diameter, 0, Colors.alpha(color, (1 - t) * 0.8f * opacity));
	}
}
