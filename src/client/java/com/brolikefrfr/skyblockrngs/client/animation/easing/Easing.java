package com.brolikefrfr.skyblockrngs.client.animation.easing;

import java.util.HashMap;
import java.util.Map;

import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;

/** Easing curves. Every curve maps 0 to 0 and 1 to 1. */
public final class Easing {
	@FunctionalInterface
	public interface Curve {
		float at(float t);
	}

	private static final Map<String, Curve> CURVES = new HashMap<>();

	static {
		CURVES.put("Linear", t -> t);
		CURVES.put("Ease in", t -> t * t);
		CURVES.put("Ease out", out(t -> t * t));
		CURVES.put("Ease in out", inOut(t -> t * t));
		CURVES.put("Cubic in", t -> t * t * t);
		CURVES.put("Cubic out", out(t -> t * t * t));
		CURVES.put("Cubic in out", inOut(t -> t * t * t));
		CURVES.put("Quartic out", out(t -> t * t * t * t));
		CURVES.put("Quintic out", out(t -> t * t * t * t * t));
		Curve back = t -> 2.70158f * t * t * t - 1.70158f * t * t;
		CURVES.put("Back in", back);
		CURVES.put("Back out", out(back));
		CURVES.put("Elastic out", t -> t == 0 || t == 1 ? t : (float) (Math.pow(2, -10 * t) * Math.sin((t * 10 - 0.75) * 2 * Math.PI / 3) + 1));
		CURVES.put("Bounce out", Easing::bounce);
		CURVES.put("Sine in out", t -> (float) (0.5 - Math.cos(t * Math.PI) / 2));
		Curve exponential = t -> (float) ((Math.pow(2, 10 * t) - 1) / 1023);
		CURVES.put("Exponential in", exponential);
		CURVES.put("Exponential out", out(exponential));

		if (!CURVES.keySet().containsAll(StyleOptions.EASINGS)) {
			throw new IllegalStateException("An easing has no curve");
		}
	}

	private Easing() {
	}

	public static float ease(String name, float t) {
		return CURVES.getOrDefault(name, CURVES.get("Linear")).at(clamp01(t));
	}

	public static float clamp01(float t) {
		return Math.max(0, Math.min(1, t));
	}

	public static float lerp(float t, float from, float to) {
		return from + (to - from) * t;
	}

	/** Progress of {@code time} through a window; a window without length is a step. */
	public static float progress(float time, float start, float length) {
		return length <= 0 ? time >= start ? 1 : 0 : clamp01((time - start) / length);
	}

	private static Curve out(Curve in) {
		return t -> 1 - in.at(1 - t);
	}

	private static Curve inOut(Curve in) {
		return t -> t < 0.5f ? in.at(t * 2) / 2 : 1 - in.at((1 - t) * 2) / 2;
	}

	private static float bounce(float t) {
		float n = 7.5625f;
		float d = 2.75f;

		if (t < 1 / d) {
			return n * t * t;
		} else if (t < 2 / d) {
			float u = t - 1.5f / d;
			return n * u * u + 0.75f;
		} else if (t < 2.5f / d) {
			float u = t - 2.25f / d;
			return n * u * u + 0.9375f;
		}

		float u = t - 2.625f / d;
		return n * u * u + 0.984375f;
	}
}
