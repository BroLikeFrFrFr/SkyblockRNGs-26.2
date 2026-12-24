package com.brolikefrfr.skyblockrngs.client.sound;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;

import javax.sound.sampled.AudioFormat;

import net.minecraft.client.sounds.AudioStream;

/** Makes a 16-bit stream louder than the file, because the game stops at the volume of the file. */
record LouderStream(AudioStream stream, float factor) implements AudioStream {
	/** From here on, peaks are pressed together instead of cut off, which would crackle. */
	private static final float KNEE = 0.8f;

	@Override
	public AudioFormat getFormat() {
		return stream.getFormat();
	}

	@Override
	public ByteBuffer read(int size) throws IOException {
		ByteBuffer buffer = stream.read(size);

		if (buffer != null) {
			ShortBuffer samples = buffer.asShortBuffer();

			for (int i = 0; i < samples.limit(); i++) {
				samples.put(i, louder(samples.get(i), factor));
			}
		}

		return buffer;
	}

	@Override
	public void close() throws IOException {
		stream.close();
	}

	static short louder(short sample, float factor) {
		float value = sample / 32768f * factor;
		float size = Math.abs(value);

		if (size > KNEE) {
			value = Math.copySign(KNEE + (1 - KNEE) * (float) Math.tanh((size - KNEE) / (1 - KNEE)), value);
		}

		return (short) Math.round(value * 32767);
	}
}
