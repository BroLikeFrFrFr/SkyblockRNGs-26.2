package com.brolikefrfr.skyblockrngs.client.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Rounded shapes made from plain fills. */
public final class Shapes {
	/** Draws without rounded corners. Set by the menu while it is drawing itself. */
	public static boolean square;

	private Shapes() {
	}

	public static void roundRect(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int argb) {
		int r = square ? 0 : Math.min(radius, Math.min(width, height) / 2);

		if (width <= 0 || height <= 0 || argb >>> 24 == 0) {
			return;
		}

		graphics.fill(x, y + r, x + width, y + height - r, argb);

		for (int row = 0; row < r; row++) {
			double dy = r - row - 0.5;
			double exact = r - Math.sqrt(r * r - dy * dy);
			int inset = (int) Math.ceil(exact);
			graphics.fill(x + inset, y + row, x + width - inset, y + row + 1, argb);
			graphics.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, argb);
			float edge = (float) (inset - exact);

			if (edge > 0.05f && inset > 0) {
				int soft = Colors.fade(argb, edge);
				graphics.fill(x + inset - 1, y + row, x + inset, y + row + 1, soft);
				graphics.fill(x + width - inset, y + row, x + width - inset + 1, y + row + 1, soft);
				graphics.fill(x + inset - 1, y + height - row - 1, x + inset, y + height - row, soft);
				graphics.fill(x + width - inset, y + height - row - 1, x + width - inset + 1, y + height - row, soft);
			}
		}
	}

	/** A panel with a one-pixel border. */
	public static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int fill, int border) {
		roundRect(graphics, x, y, width, height, radius, border);
		roundRect(graphics, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), fill | 0xFF000000);
	}
}
