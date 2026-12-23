package com.brolikefrfr.skyblockrngs.client.animation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.brolikefrfr.skyblockrngs.client.animation.easing.Easing;
import com.brolikefrfr.skyblockrngs.client.animation.keyframes.Keyframes;
import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;

class MotionTest {
	@BeforeAll
	static void start() {
		TestItems.start();
	}

	private static final Runnable SILENT = () -> {
	};

	private static Pose at(Motion motion, float time) {
		Pose pose = new Pose();
		motion.sample(time, pose);
		return pose;
	}

	@Test
	void easingsStartAndEndInTheRightPlace() {
		for (String name : StyleOptions.EASINGS) {
			assertEquals(0, Easing.ease(name, 0), 0.002, name);
			assertEquals(1, Easing.ease(name, 1), 0.002, name);
			assertEquals(0, Easing.ease(name, -5), 0.002, name);
			assertEquals(1, Easing.ease(name, 5), 0.002, name);
		}
	}

	@Test
	void classicMovesLikeATotem() {
		Motion motion = new Motion(new Values(StyleOptions.SET), 1);
		assertEquals(3000, motion.duration());

		// The game's own formula, written out: progress, curve, distance and turn.
		for (float t = 0; t <= 1; t += 0.05f) {
			double curve = 10.25 * Math.pow(t, 5) - 24.95 * Math.pow(t, 4) + 25.5 * Math.pow(t, 3) - 13.8 * t * t + 4 * t;
			double near = Math.abs(Math.sin(curve * Math.PI));
			Pose pose = at(motion, t * 3000);
			assertEquals(1 / (10 - 9 * near), pose.scale, 0.005, "scale at " + t);
			assertEquals(900 * near - 180, pose.rotY, 0.5, "turn at " + t);
			assertEquals(6 * Math.cos(t * 8), pose.rotX, 0.01, "tilt at " + t);
		}

		// The front faces the player while the item is shown.
		assertEquals(720, at(motion, 1500).rotY, 5);
		assertEquals(0, at(motion, 0).opacity, 0.001);
		assertEquals(1, at(motion, 1500).opacity, 0.001);
		assertEquals(0, at(motion, 3000).opacity, 0.001);
	}

	@Test
	void customMovementStillWorks() {
		Motion motion = new Motion(new Values(StyleOptions.SET).set(StyleOptions.MOTION, "Custom"), 1);
		assertEquals(0.05, at(motion, 0).scale, 0.001);
		assertEquals(1.15, at(motion, 600).scale, 0.02);
		assertEquals(1, at(motion, 900).scale, 0.001);
		assertTrue(StyleOptions.used(StyleOptions.ROT_Y, new Values(StyleOptions.SET).set(StyleOptions.MOTION, "Custom")));
		assertTrue(!StyleOptions.used(StyleOptions.ROT_Y, new Values(StyleOptions.SET)) && StyleOptions.used(StyleOptions.ITEM_SIZE, new Values(StyleOptions.SET)));
	}

	@Test
	void nothingJumps() {
		for (String preset : Presets.names())
		for (String kind : new String[] {StyleOptions.TOTEM, "Custom"}) {
			Motion motion = new Motion(Presets.values(preset).flatten().set(StyleOptions.MOTION, kind), 7);
			Pose last = at(motion, 0);

			for (float t = 1; t <= motion.duration(); t++) {
				Pose now = at(motion, t);
				assertTrue(Math.abs(now.scale - last.scale) < 0.05, preset + " scale at " + t);
				assertTrue(Math.abs(now.y - last.y) < 2, preset + " position at " + t);
				assertTrue(Math.abs(now.rotY - last.rotY) < 12, preset + " rotation at " + t);
				assertTrue(now.scale >= 0 && now.opacity >= 0 && now.opacity <= 1, preset + " at " + t);
				last = now;
			}
		}
	}

	@Test
	void theFrameRateDoesNotMatter() {
		for (int fps : new int[] {30, 60, 144, 360}) {
			Playback playback = new Playback(TestItems.drop("chimera", true), new Values(StyleOptions.SET), 1);
			int[] sounds = {0};
			double clock = 0;

			while (!playback.finished()) {
				playback.advance((long) clock, 1, () -> sounds[0]++);
				clock += 1000d / fps;
			}

			assertEquals(1, sounds[0], fps + " fps");
			assertEquals(3000, clock, 110, fps + " fps");
		}
	}

	@Test
	void aLagSpikeDoesNotSkipTheReveal() {
		Playback playback = new Playback(TestItems.drop("chimera", true), new Values(StyleOptions.SET), 1);
		playback.advance(0, 1, SILENT);
		playback.advance(1, 1, SILENT);
		playback.advance(9000, 1, SILENT);
		assertTrue(playback.time() <= Playback.MAX_STEP + 1);
	}

	@Test
	void keyframesSurviveStorageAndInterpolate() {
		Keyframes keyframes = Keyframes.defaults();
		assertEquals(keyframes.toString(), Keyframes.parse(keyframes.toString()).toString());
		assertEquals(5, Keyframes.parse("nonsense;1,2,3").frames.size(), "damaged data falls back to the defaults");
		Keyframes line = Keyframes.parse("0,0,0,0,0,0,0,0,Linear;1,1,100,0,0,360,0,1,Linear");
		assertArrayEquals(new float[] {0.5f, 50, 0, 0, 180, 0, 0.5f}, line.at(0.5f), 0.001f);
		assertArrayEquals(line.at(1), line.at(2), 0.001f);
		assertEquals(0, Keyframes.parse("0,1,NaN,0,0,0,0,9,Linear").frames.getFirst().values()[1]);
	}

	@Test
	void keyframesReplaceTheMovement() {
		Values style = new Values(StyleOptions.SET).set(StyleOptions.KEYFRAMES, true).set(StyleOptions.KEYFRAME_DATA, "0,2,0,0,0,0,0,1,Linear;1,4,0,0,0,0,0,1,Linear");
		Motion motion = new Motion(style, 1);
		assertEquals(3, at(motion, motion.duration() / 2).scale, 0.001);
	}
}
