package com.brolikefrfr.skyblockrngs.client.animation;

/** Repeatable random numbers: the same inputs always give the same result, so any moment can be redrawn. */
public final class Noise {
	private Noise() {
	}

	/** @return a value from 0 up to 1 */
	public static float at(long seed, int index) {
		long z = seed + index * 0x9E3779B97F4A7C15L;
		z = (z ^ z >>> 30) * 0xBF58476D1CE4E5B9L;
		z = (z ^ z >>> 27) * 0x94D049BB133111EBL;
		return ((z ^ z >>> 31) >>> 40) / (float) (1 << 24);
	}
}
