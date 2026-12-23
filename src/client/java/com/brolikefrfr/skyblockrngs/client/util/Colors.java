package com.brolikefrfr.skyblockrngs.client.util;

/** Helpers for packed colours. */
public final class Colors {
	private Colors() {
	}

	/** Combines an RGB colour with an opacity from 0 to 1. */
	public static int alpha(int rgb, float alpha) {
		return Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24 | rgb & 0xFFFFFF;
	}

	/** Multiplies the opacity that {@code argb} already has. */
	public static int fade(int argb, float alpha) {
		return alpha(argb, (argb >>> 24) / 255f * alpha);
	}

	public static int mix(int from, int to, float t) {
		float amount = Math.max(0, Math.min(1, t));
		int a = channel(from >>> 24, to >>> 24, amount);
		int r = channel(from >> 16 & 0xFF, to >> 16 & 0xFF, amount);
		int g = channel(from >> 8 & 0xFF, to >> 8 & 0xFF, amount);
		int b = channel(from & 0xFF, to & 0xFF, amount);
		return a << 24 | r << 16 | g << 8 | b;
	}

	private static int channel(int from, int to, float t) {
		return Math.round(from + (to - from) * t);
	}

	/** @return RGB without alpha; all inputs from 0 to 1, hue wraps around */
	public static int hsv(float h, float s, float v) {
		float hue = (h - (float) Math.floor(h)) * 6;
		int sector = (int) hue;
		float f = hue - sector;
		float p = v * (1 - s);
		float q = v * (1 - s * f);
		float t = v * (1 - s * (1 - f));
		return switch (sector) {
			case 0 -> rgb(v, t, p);
			case 1 -> rgb(q, v, p);
			case 2 -> rgb(p, v, t);
			case 3 -> rgb(p, q, v);
			case 4 -> rgb(t, p, v);
			default -> rgb(v, p, q);
		};
	}

	private static int rgb(float r, float g, float b) {
		return Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
	}

	/** @return hue, saturation and value from 0 to 1 */
	public static float[] toHsv(int rgb) {
		float r = (rgb >> 16 & 0xFF) / 255f;
		float g = (rgb >> 8 & 0xFF) / 255f;
		float b = (rgb & 0xFF) / 255f;
		float max = Math.max(r, Math.max(g, b));
		float delta = max - Math.min(r, Math.min(g, b));
		float h = 0;

		if (delta > 0) {
			h = max == r ? (g - b) / delta : max == g ? (b - r) / delta + 2 : (r - g) / delta + 4;
			h = (h / 6 + 1) % 1;
		}

		return new float[] {h, max == 0 ? 0 : delta / max, max};
	}

	/** Perceived brightness from 0 to 1. */
	public static float luminance(int rgb) {
		return ((rgb >> 16 & 0xFF) * 0.299f + (rgb >> 8 & 0xFF) * 0.587f + (rgb & 0xFF) * 0.114f) / 255;
	}

	/** A partner colour for gradients: a neighbouring hue that is always bright enough to read. */
	public static int partner(int rgb) {
		float[] hsv = toHsv(rgb);
		return hsv(hsv[0] + 0.09f, Math.max(0, hsv[1] * 0.75f), Math.max(0.75f, Math.min(1, hsv[2] + 0.3f)));
	}

	/** Lightens colours that would disappear against a dark game, for glows and particles. */
	public static int visible(int rgb) {
		float light = luminance(rgb);
		return (light < 0.22f ? mix(rgb, 0xFFFFFF, (0.22f - light) * 1.6f) : rgb) & 0xFFFFFF;
	}
}
