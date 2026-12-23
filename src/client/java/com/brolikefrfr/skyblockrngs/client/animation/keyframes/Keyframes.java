package com.brolikefrfr.skyblockrngs.client.animation.keyframes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.brolikefrfr.skyblockrngs.client.animation.Pose;
import com.brolikefrfr.skyblockrngs.client.animation.easing.Easing;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;

/** A custom movement. Stored as text so that it travels with presets and share codes. */
public final class Keyframes {
	/** Property names in storage order. */
	public static final List<String> PROPERTIES = List.of("Scale", "X", "Y", "Pitch", "Turn", "Roll", "Opacity");
	private static final float[] MIN = {0, -400, -300, -2160, -2160, -2160, 0};
	private static final float[] MAX = {4, 400, 300, 2160, 2160, 2160, 1};
	private static final int MAX_FRAMES = 40;

	/** @param at position in the animation from 0 to 1; @param easing curve towards the next keyframe */
	public record Keyframe(float at, float[] values, String easing) {
		public Keyframe {
			at = Easing.clamp01(at);
			values = values.clone();

			for (int i = 0; i < values.length; i++) {
				values[i] = clamp(i, values[i]);
			}
		}

		public Keyframe with(int property, float value) {
			float[] changed = values.clone();
			changed[property] = value;
			return new Keyframe(at, changed, easing);
		}
	}

	public final List<Keyframe> frames = new ArrayList<>();

	public static float min(int property) {
		return MIN[property];
	}

	public static float max(int property) {
		return MAX[property];
	}

	private static float clamp(int property, float value) {
		return Float.isFinite(value) ? Math.max(MIN[property], Math.min(MAX[property], value)) : property == 0 || property == 6 ? 1 : 0;
	}

	/** A sensible starting point: the shape of the Classic preset. */
	public static Keyframes defaults() {
		Keyframes result = new Keyframes();
		result.frames.add(new Keyframe(0, new float[] {0.05f, 0, 45, -25, -540, 12, 0}, "Cubic out"));
		result.frames.add(new Keyframe(0.12f, new float[] {1.15f, 0, 0, 0, -90, 0, 1}, "Sine in out"));
		result.frames.add(new Keyframe(0.26f, new float[] {1, 0, 0, 0, 0, 0, 1}, "Sine in out"));
		result.frames.add(new Keyframe(0.8f, new float[] {1, 0, -4, 0, 12, 0, 1}, "Cubic in"));
		result.frames.add(new Keyframe(1, new float[] {0.15f, 0, 0, 0, 200, 0, 0}, "Linear"));
		return result;
	}

	/** Reads stored keyframes. Damaged entries are skipped, and no usable entries means the defaults. */
	public static Keyframes parse(String text) {
		Keyframes result = new Keyframes();

		for (String part : text.split(";")) {
			String[] fields = part.split(",");

			if (fields.length != PROPERTIES.size() + 2 || result.frames.size() >= MAX_FRAMES || !StyleOptions.EASINGS.contains(fields[fields.length - 1])) {
				continue;
			}

			try {
				float[] values = new float[PROPERTIES.size()];

				for (int i = 0; i < values.length; i++) {
					values[i] = Float.parseFloat(fields[i + 1]);
				}

				result.frames.add(new Keyframe(Float.parseFloat(fields[0]), values, fields[fields.length - 1]));
			} catch (NumberFormatException e) {
				continue;
			}
		}

		if (result.frames.isEmpty()) {
			return defaults();
		}

		result.sort();
		return result;
	}

	public void sort() {
		frames.sort(Comparator.comparingDouble(Keyframe::at));
	}

	public boolean full() {
		return frames.size() >= MAX_FRAMES;
	}

	@Override
	public String toString() {
		StringBuilder text = new StringBuilder();

		for (Keyframe frame : frames) {
			text.append(text.isEmpty() ? "" : ";").append(number(frame.at));

			for (float value : frame.values) {
				text.append(',').append(number(value));
			}

			text.append(',').append(frame.easing);
		}

		return text.toString();
	}

	private static String number(float value) {
		return String.format(Locale.ROOT, "%.3f", value).replaceFirst("\\.?0+$", "");
	}

	/** The values at {@code progress}, from 0 to 1. */
	public float[] at(float progress) {
		Keyframe before = frames.getFirst();
		Keyframe after = before;

		for (Keyframe frame : frames) {
			after = frame;

			if (frame.at > progress) {
				break;
			}

			before = frame;
		}

		float t = Easing.ease(before.easing, Easing.progress(progress, before.at, after.at - before.at));
		float[] result = new float[PROPERTIES.size()];

		for (int i = 0; i < result.length; i++) {
			result[i] = Easing.lerp(t, before.values[i], after.values[i]);
		}

		return result;
	}

	public void apply(float progress, Pose pose) {
		float[] v = at(progress);
		pose.scale = Math.max(0, v[0]);
		pose.x = v[1];
		pose.y = v[2];
		pose.rotX = v[3];
		pose.rotY = v[4];
		pose.rotZ = v[5];
		pose.opacity = Easing.clamp01(v[6]);
	}
}
