package com.brolikefrfr.skyblockrngs.client.sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LouderStreamTest {
	@Test
	void quietSoundsAreTwiceAsLoud() {
		assertEquals(0, LouderStream.louder((short) 0, 2));
		assertEquals(2000, LouderStream.louder((short) 1000, 2), 1);
		assertEquals(-2000, LouderStream.louder((short) -1000, 2), 1);
	}

	@Test
	void loudSoundsNeverFlipOver() {
		short last = Short.MIN_VALUE;

		for (int sample = Short.MIN_VALUE; sample <= Short.MAX_VALUE; sample++) {
			short louder = LouderStream.louder((short) sample, 2);
			assertTrue(louder >= last, "louder input stays louder at " + sample);
			assertTrue(Math.abs(louder) >= Math.abs(sample) - 1 || Math.abs(sample) > 32000, "never quieter at " + sample);
			last = louder;
		}

		assertTrue(last > 32000);
	}
}
