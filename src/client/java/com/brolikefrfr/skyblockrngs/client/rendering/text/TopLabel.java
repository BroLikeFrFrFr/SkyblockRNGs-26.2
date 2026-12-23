package com.brolikefrfr.skyblockrngs.client.rendering.text;

import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The word at the top of the screen that tells tests and replays apart from real drops. */
public final class TopLabel {
	private TopLabel() {
	}

	/** @param label "TEST", "REPLAY", or null for nothing. The pose must not be transformed. */
	public static void draw(GuiGraphicsExtractor graphics, Font font, String label, int width, int height) {
		if (label == null) {
			return;
		}

		int color = switch (label) {
			case "TEST" -> 0xFFFFD24A;
			default -> 0xFF9FC5FF;
		};
		float scale = Math.max(1, Math.round(height / 360f * 2.5f));
		graphics.nextStratum();
		graphics.pose().pushMatrix();
		graphics.pose().translate(width / 2f, height * 0.02f);
		graphics.pose().scale(scale, scale);
		int half = font.width(label) / 2;
		Shapes.roundRect(graphics, -half - 6, 0, half * 2 + 12, 14, 4, 0xB0101014);
		graphics.text(font, label, -half, 3, color, true);
		graphics.pose().popMatrix();
	}
}
