package com.brolikefrfr.skyblockrngs.client.animation;

import static com.brolikefrfr.skyblockrngs.client.animation.easing.Easing.clamp01;
import static com.brolikefrfr.skyblockrngs.client.animation.easing.Easing.ease;
import static com.brolikefrfr.skyblockrngs.client.animation.easing.Easing.lerp;
import static com.brolikefrfr.skyblockrngs.client.animation.easing.Easing.progress;

import com.brolikefrfr.skyblockrngs.client.animation.keyframes.Keyframes;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;

/** Works out the item's pose for any moment. It depends only on the time, never on the frame rate. */
public final class Motion {
	public final float appear;
	public final float impact;
	public final float display;
	public final float disappear;
	private final Values style;
	private final float randomAngle;
	private final Keyframes keyframes;
	private final boolean totem;

	public Motion(Values style, long seed) {
		this.style = style;
		appear = style.num(StyleOptions.APPEAR);
		impact = style.num(StyleOptions.IMPACT);
		display = style.num(StyleOptions.DISPLAY);
		disappear = style.num(StyleOptions.DISAPPEAR);
		randomAngle = (float) (Noise.at(seed, 1) * Math.PI * 2);
		totem = style.str(StyleOptions.MOTION).equals(StyleOptions.TOTEM);
		keyframes = style.on(StyleOptions.KEYFRAMES) ? Keyframes.parse(style.str(StyleOptions.KEYFRAME_DATA)) : null;
	}

	public float duration() {
		return appear + impact + display + disappear;
	}

	public float exitStart() {
		return appear + impact + display;
	}

	/** Largest scale the item can reach, used to size the drawing area. */
	public float maxScale() {
		if (keyframes != null) {
			float max = 1;

			for (Keyframes.Keyframe frame : keyframes.frames) {
				max = Math.max(max, frame.values()[0]);
			}

			return max * 1.1f;
		}

		if (totem) {
			return 1;
		}

		float max = Math.max(Math.max(style.num(StyleOptions.SCALE_START), style.num(StyleOptions.SCALE_OVER)), style.num(StyleOptions.SCALE_REST));
		return Math.max(max, style.num(StyleOptions.SCALE_REST) * style.num(StyleOptions.SCALE_END)) * (1 + style.num(StyleOptions.BOUNCE));
	}

	public void sample(float time, Pose out) {
		if (keyframes != null) {
			keyframes.apply(clamp01(time / duration()), out);
			return;
		}

		if (totem) {
			totem(time, out);
			return;
		}

		float in = progress(time, 0, appear);
		float hit = progress(time, appear, impact);
		float leave = progress(time, exitStart(), disappear);
		float grow = ease(style.str(StyleOptions.EASE_APPEAR), in);
		float settle = ease(style.str(StyleOptions.EASE_IMPACT), hit);
		float turn = ease(style.str(StyleOptions.EASE_ROTATE), progress(time, 0, appear + impact));
		float exit = ease(style.str(StyleOptions.EASE_DISAPPEAR), leave);

		float over = style.num(StyleOptions.SCALE_OVER);
		out.scale = hit <= 0 ? lerp(grow, style.num(StyleOptions.SCALE_START), over) : lerp(settle, over, style.num(StyleOptions.SCALE_REST));
		out.scale += (float) Math.sin(hit * Math.PI * 2 * style.num(StyleOptions.BOUNCES)) * style.num(StyleOptions.BOUNCE) * (1 - hit);
		out.scale = Math.max(0, out.scale * lerp(exit, 1, style.num(StyleOptions.SCALE_END)));

		// The idle movement grows from nothing, so there is never a jump.
		float idleTime = Math.max(0, time - appear);
		float idle = progress(time, appear, Math.max(400, impact));
		out.x = 0;
		out.y = -wave(idleTime, style.num(StyleOptions.FLOAT_TIME)) * style.num(StyleOptions.FLOAT) * idle;
		move(out, StyleOptions.ENTER_FROM, style.num(StyleOptions.ENTER_DISTANCE) * (1 - grow));
		move(out, StyleOptions.EXIT_TO, style.num(StyleOptions.EXIT_DISTANCE) * exit);

		float tilt = style.num(StyleOptions.TILT) * idle;
		out.rotX = lerp(turn, style.num(StyleOptions.ROT_X), style.num(StyleOptions.REST_X)) + tilt * (float) Math.cos(time / 320);
		out.rotY = lerp(turn, style.num(StyleOptions.ROT_Y), style.num(StyleOptions.REST_Y))
				+ wave(idleTime, style.num(StyleOptions.SWAY_TIME)) * style.num(StyleOptions.SWAY) * idle
				+ style.num(StyleOptions.SPIN) * idleTime / 1000 + style.num(StyleOptions.ROT_END) * exit;
		out.rotZ = lerp(turn, style.num(StyleOptions.ROT_Z), style.num(StyleOptions.REST_Z)) + tilt * 0.6f * (float) Math.sin(time / 410) * idle;
		float rest = style.num(StyleOptions.FADE_REST);
		out.opacity = clamp01(lerp(clamp01(in * 2), style.num(StyleOptions.FADE_START), rest) * lerp(exit, 1, style.num(StyleOptions.FADE_END)));
	}

	/**
	 * The movement of an activated Totem of Undying, with the numbers the game itself uses: tiny and spinning fast, rushing
	 * closer, almost still at full size, and back again. The timing options stretch its three parts.
	 */
	private void totem(float time, Pose out) {
		float leave = progress(time, exitStart(), disappear);
		float t = time < appear ? 0.2f * progress(time, 0, appear) : 0.2f + 0.6f * progress(time, appear, impact + display) + 0.2f * leave;
		float curve = t * (4 + t * (-13.8f + t * (25.5f + t * (-24.95f + t * 10.25f))));
		float near = Math.abs((float) Math.sin(curve * Math.PI));
		out.scale = 1 / (10 - 9 * near);
		out.x = 0;
		out.y = 0;
		// Half a turn less than the game, because the item renderer already adds it.
		out.rotY = 900 * near - 180;
		out.rotX = 6 * (float) Math.cos(t * 8);
		out.rotZ = out.rotX;
		out.opacity = clamp01(time / 120) * (1 - progress(leave, 0.75f, 0.25f));
	}

	private static float wave(float time, float period) {
		return (float) Math.sin(time / period * Math.PI * 2);
	}

	private void move(Pose out, Option direction, float distance) {
		switch (style.str(direction)) {
			case "Below" -> out.y += distance;
			case "Above" -> out.y -= distance;
			case "Left" -> out.x -= distance;
			case "Right" -> out.x += distance;
			case "Random" -> {
				out.x += (float) Math.cos(randomAngle) * distance;
				out.y += (float) Math.sin(randomAngle) * distance;
			}
			default -> {
			}
		}
	}
}
