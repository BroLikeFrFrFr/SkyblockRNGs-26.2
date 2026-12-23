package com.brolikefrfr.skyblockrngs.client.rendering.effects;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** White sprites that are tinted when drawn. All of them were made for this mod. */
public enum Fx {
	GLOW, SPARKLE, STAR, DIAMOND, SQUARE, CONFETTI, DUST, LIGHT, RING, HEART, RAY, VIGNETTE;

	private static final int SIZE = 64;
	private final Identifier texture = SkyblockRNGs.id("textures/fx/" + name().toLowerCase(java.util.Locale.ROOT) + ".png");

	/** Draws centred on x and y. {@code degrees} turns clockwise. */
	public void draw(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float degrees, int argb) {
		if (argb >>> 24 < 2) {
			return;
		}

		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);

		if (degrees != 0) {
			graphics.pose().rotate((float) Math.toRadians(degrees));
		}

		graphics.pose().scale(width / SIZE, height / SIZE);
		graphics.blit(RenderPipelines.GUI_TEXTURED, texture, -SIZE / 2, -SIZE / 2, 0, 0, SIZE, SIZE, SIZE, SIZE, argb);
		graphics.pose().popMatrix();
	}
}
