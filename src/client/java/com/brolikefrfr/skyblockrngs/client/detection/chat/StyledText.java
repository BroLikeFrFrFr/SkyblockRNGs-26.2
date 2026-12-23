package com.brolikefrfr.skyblockrngs.client.detection.chat;

import java.util.Arrays;
import java.util.Optional;

import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

/**
 * Chat text with formatting removed, keeping the colour of every character. Hypixel mixes real
 * component styles with legacy section-sign codes, so both are understood.
 */
public final class StyledText {
	public static final int NO_COLOR = -1;
	private static final String CODES = "0123456789abcdef";
	private static final int[] LEGACY = {
			0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
			0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
	};

	private final StringBuilder plain = new StringBuilder();
	private int[] colors = new int[64];

	private StyledText() {
	}

	public static StyledText of(FormattedText text) {
		StyledText result = new StyledText();
		text.visit((style, part) -> {
			result.append(part, style.getColor() == null ? NO_COLOR : style.getColor().getValue());
			return Optional.empty();
		}, Style.EMPTY);
		return result;
	}

	private void append(String part, int baseColor) {
		int color = baseColor;

		for (int i = 0; i < part.length(); i++) {
			char c = part.charAt(i);

			if (c == '\u00A7') {
				if (++i < part.length()) {
					char code = Character.toLowerCase(part.charAt(i));
					int index = CODES.indexOf(code);

					if (index >= 0) {
						color = LEGACY[index];
					} else if (code == 'r') {
						color = baseColor;
					}
				}

				continue;
			}

			if (plain.length() == colors.length) {
				colors = Arrays.copyOf(colors, colors.length * 2);
			}

			colors[plain.length()] = color;
			plain.append(c);
		}
	}

	public String plain() {
		return plain.toString();
	}

	/** Colour of the character at {@code index}, or {@link #NO_COLOR}. */
	public int colorAt(int index) {
		return index >= 0 && index < plain.length() ? colors[index] : NO_COLOR;
	}
}