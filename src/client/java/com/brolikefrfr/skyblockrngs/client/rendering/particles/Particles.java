package com.brolikefrfr.skyblockrngs.client.rendering.particles;

import com.brolikefrfr.skyblockrngs.client.animation.Noise;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.rendering.effects.Fx;
import com.brolikefrfr.skyblockrngs.client.util.Colors;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Particles whose position is calculated from the time alone. Nothing is stored or updated, so they look the
 * same at every frame rate and the timeline can be dragged in both directions.
 */
public final class Particles {
	private Particles() {
	}

	/** @param rainbow gives every particle its own colour */
	public static void draw(GuiGraphicsExtractor graphics, Values style, Values settings, float time, float x, float y, float unit, float itemSize,
			int color, boolean rainbow, float opacity, long seed) {
		if (!style.on(StyleOptions.PARTICLES) || opacity <= 0) {
			return;
		}

		boolean low = settings.on(Settings.LOW_PERFORMANCE);
		int limit = settings.integer(Settings.MAX_PARTICLES);
		int burst = Math.min(limit, style.integer(StyleOptions.PARTICLE_COUNT));
		int ambient = low ? 0 : Math.min(limit - burst, style.integer(StyleOptions.PARTICLE_AMBIENT));
		String kind = style.str(StyleOptions.PARTICLE_STYLE);
		float alpha = opacity * style.num(StyleOptions.PARTICLE_OPACITY);
		float age = time - style.num(StyleOptions.PARTICLES_AT);

		if (low) {
			burst = Math.min(burst, 16);
		}

		if (age >= 0) {
			for (int i = 0; i < burst; i++) {
				burst(graphics, style, kind, i, burst, age, x, y, unit, itemSize, tint(color, rainbow, i, seed), alpha, seed);
			}

			for (int i = 0; i < ambient; i++) {
				ambient(graphics, style, kind, i, age, x, y, unit, itemSize, tint(color, rainbow, i, seed), alpha, seed);
			}
		}
	}

	private static int tint(int color, boolean rainbow, int i, long seed) {
		int base = rainbow ? Colors.hsv(Noise.at(seed, i * 7 + 900), 0.65f, 1) : color;
		// A few lighter ones make a single colour look alive.
		return Colors.mix(base, 0xFFFFFF, Noise.at(seed, i * 7 + 901) * 0.45f);
	}

	private static Fx sprite(String kind, int i) {
		return switch (kind) {
			case "Stars" -> Fx.STAR;
			case "Diamonds" -> Fx.DIAMOND;
			case "Small squares" -> Fx.SQUARE;
			case "Confetti" -> i % 3 == 0 ? Fx.SQUARE : Fx.CONFETTI;
			case "Magical dust" -> i % 5 == 0 ? Fx.SPARKLE : Fx.DUST;
			case "Soft light" -> Fx.LIGHT;
			case "Circular burst" -> i % 2 == 0 ? Fx.LIGHT : Fx.SPARKLE;
			case "Floating hearts" -> Fx.HEART;
			default -> Fx.SPARKLE;
		};
	}

	private static void burst(GuiGraphicsExtractor graphics, Values style, String kind, int i, int count, float age, float x, float y, float unit,
			float itemSize, int color, float alpha, long seed) {
		int n = i * 8 + 20;
		float life = style.num(StyleOptions.PARTICLE_LIFE) * (0.65f + 0.35f * Noise.at(seed, n));

		if (age >= life) {
			return;
		}

		boolean circle = kind.equals("Circular burst");
		double spread = style.num(StyleOptions.PARTICLE_SPREAD) * Math.PI;
		double angle = circle ? i * Math.PI * 2 / count : -Math.PI / 2 + (Noise.at(seed, n + 1) * 2 - 1) * spread;
		float speed = style.num(StyleOptions.PARTICLE_SPEED) * (circle ? 1 : 0.35f + 0.65f * Noise.at(seed, n + 2));
		float seconds = age / 1000;
		// Air drag: fast at first, then slowing down.
		float distance = (itemSize * 0.42f + speed * unit * (1 - (float) Math.exp(-2.6f * seconds)) / 1.6f);
		float px = x + (float) Math.cos(angle) * distance;
		float py = y + (float) Math.sin(angle) * distance + style.num(StyleOptions.PARTICLE_GRAVITY) * unit * seconds * seconds;

		if (kind.equals("Floating hearts")) {
			px += (float) Math.sin(seconds * 4 + i) * 5 * unit;
			py -= 45 * unit * seconds;
		}

		float left = 1 - age / life;
		float size = style.num(StyleOptions.PARTICLE_SIZE) * unit * (0.6f + 0.8f * Noise.at(seed, n + 3)) * (0.4f + 0.6f * left);
		boolean confetti = kind.equals("Confetti");
		float flip = confetti ? Math.abs((float) Math.cos(seconds * 7 + i)) * 0.8f + 0.2f : 1;
		sprite(kind, i).draw(graphics, px, py, size * flip, size, spin(style, kind, i, n, seconds, seed), Colors.alpha(color, Math.min(1, left * 1.8f) * alpha));
	}

	private static void ambient(GuiGraphicsExtractor graphics, Values style, String kind, int i, float age, float x, float y, float unit, float itemSize,
			int color, float alpha, long seed) {
		float life = 900 + 900 * Noise.at(seed, i * 5 + 5000);
		float shifted = age - 250 - Noise.at(seed, i * 5 + 5001) * life;

		if (shifted < 0) {
			return;
		}

		int cycle = (int) (shifted / life);
		float t = shifted / life - cycle;
		int n = i * 5 + 5002 + cycle * 977;
		double angle = Noise.at(seed, n) * Math.PI * 2;
		float radius = itemSize * (0.42f + 0.55f * Noise.at(seed, n + 1));
		float glow = (float) Math.sin(t * Math.PI);
		float size = style.num(StyleOptions.PARTICLE_SIZE) * unit * (0.5f + 0.7f * Noise.at(seed, n + 2)) * glow;
		sprite(kind, i).draw(graphics, x + (float) Math.cos(angle) * radius, y + (float) Math.sin(angle) * radius - t * 10 * unit, size, size,
				spin(style, kind, i, n, age / 1000, seed), Colors.alpha(color, glow * alpha));
	}

	private static float spin(Values style, String kind, int i, int n, float seconds, long seed) {
		return kind.equals("Floating hearts") || kind.equals("Sparkles") && i % 2 == 0 ? 0
				: (Noise.at(seed, n + 4) * 2 - 1) * (style.num(StyleOptions.PARTICLE_ROTATION) * seconds + 180);
	}
}
