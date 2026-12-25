package com.brolikefrfr.skyblockrngs.client.util;

import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

/**
 * Rounded shapes made from plain rectangles. The game compares everything that is drawn with everything drawn before, so
 * hundreds of single rectangles are very slow. Each shape is therefore handed over as one piece.
 */
public final class Shapes {
	/** @param rects left, top, right, bottom and colour of every rectangle, drawn in this order */
	private record Shape(Matrix3x2fc pose, int[] rects, ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
		@Override
		public void buildVertices(VertexConsumer vertices) {
			for (int i = 0; i < rects.length; i += 5) {
				int color = rects[i + 4];
				vertices.addVertexWith2DPose(pose, rects[i], rects[i + 1]).setColor(color);
				vertices.addVertexWith2DPose(pose, rects[i], rects[i + 3]).setColor(color);
				vertices.addVertexWith2DPose(pose, rects[i + 2], rects[i + 3]).setColor(color);
				vertices.addVertexWith2DPose(pose, rects[i + 2], rects[i + 1]).setColor(color);
			}
		}

		@Override
		public RenderPipeline pipeline() {
			return RenderPipelines.GUI;
		}

		@Override
		public TextureSetup textureSetup() {
			return TextureSetup.noTexture();
		}
	}

	/** Collects the rectangles of one shape. */
	private static final class Builder {
		private final IntArrayList rects = new IntArrayList();

		void fill(int left, int top, int right, int bottom, int argb) {
			if (right > left && bottom > top && argb >>> 24 != 0) {
				rects.add(left);
				rects.add(top);
				rects.add(right);
				rects.add(bottom);
				rects.add(argb);
			}
		}

		/** The area has to contain every rectangle. */
		void draw(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
			if (rects.isEmpty()) {
				return;
			}

			Matrix3x2f pose = new Matrix3x2f(graphics.pose());
			ScreenRectangle scissor = graphics.scissorStack.peek();
			ScreenRectangle area = new ScreenRectangle(x, y, width, height).transformMaxBounds(pose);
			ScreenRectangle bounds = scissor == null ? area : scissor.intersection(area);

			if (bounds != null) {
				graphics.guiRenderState.addGuiElement(new Shape(pose, rects.toIntArray(), scissor, bounds));
			}
		}
	}

	private Shapes() {
	}

	public static void roundRect(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int argb) {
		Builder shape = new Builder();
		roundRect(shape, x, y, width, height, radius, argb);
		shape.draw(graphics, x, y, width, height);
	}

	private static void roundRect(Builder shape, int x, int y, int width, int height, int radius, int argb) {
		int r = Math.min(radius, Math.min(width, height) / 2);

		if (width <= 0 || height <= 0 || argb >>> 24 == 0) {
			return;
		}

		shape.fill(x, y + r, x + width, y + height - r, argb);

		for (int row = 0; row < r; row++) {
			double dy = r - row - 0.5;
			double exact = r - Math.sqrt(r * r - dy * dy);
			int inset = (int) Math.ceil(exact);
			shape.fill(x + inset, y + row, x + width - inset, y + row + 1, argb);
			shape.fill(x + inset, y + height - row - 1, x + width - inset, y + height - row, argb);
			float edge = (float) (inset - exact);

			if (edge > 0.05f && inset > 0) {
				int soft = Colors.fade(argb, edge);
				shape.fill(x + inset - 1, y + row, x + inset, y + row + 1, soft);
				shape.fill(x + width - inset, y + row, x + width - inset + 1, y + row + 1, soft);
				shape.fill(x + inset - 1, y + height - row - 1, x + inset, y + height - row, soft);
				shape.fill(x + width - inset, y + height - row - 1, x + width - inset + 1, y + height - row, soft);
			}
		}
	}

	/** A panel with a one-pixel border. */
	public static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int fill, int border) {
		Builder shape = new Builder();
		roundRect(shape, x, y, width, height, radius, border);
		roundRect(shape, x + 1, y + 1, width - 2, height - 2, Math.max(0, radius - 1), fill | 0xFF000000);
		shape.draw(graphics, x, y, width, height);
	}

	/** Like {@link #panel}, but the inside keeps its opacity, so that a see-through one does not show the border below it. */
	public static void window(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int radius, int fill, int border) {
		if (fill >>> 24 == 0xFF) {
			panel(graphics, x, y, width, height, radius, fill, border);
			return;
		}

		Builder shape = new Builder();
		roundRect(shape, x + 1, y + 1, width - 2, height - 2, radius - 1, fill);
		shape.fill(x, y + radius, x + 1, y + height - radius, border);
		shape.fill(x + width - 1, y + radius, x + width, y + height - radius, border);
		int above = radius;

		for (int row = 0; row < radius; row++) {
			double dy = radius - row - 0.5;
			int inset = (int) Math.ceil(radius - Math.sqrt(radius * radius - dy * dy));
			// The first row is the whole edge, the others only close the gap to the row above.
			int end = row == 0 ? width - inset : Math.max(inset + 1, above);
			shape.fill(x + inset, y + row, x + end, y + row + 1, border);
			shape.fill(x + inset, y + height - row - 1, x + end, y + height - row, border);

			if (row > 0) {
				shape.fill(x + width - end, y + row, x + width - inset, y + row + 1, border);
				shape.fill(x + width - end, y + height - row - 1, x + width - inset, y + height - row, border);
			}

			above = inset;
		}

		shape.draw(graphics, x, y, width, height);
	}

	/** A small picture. Every hash sign in {@code rows} is one pixel. */
	public static void pixels(GuiGraphicsExtractor graphics, String[] rows, int x, int y, int argb) {
		Builder shape = new Builder();
		int width = 0;

		for (int row = 0; row < rows.length; row++) {
			width = Math.max(width, rows[row].length());

			for (int start = 0; start < rows[row].length(); start++) {
				if (rows[row].charAt(start) == '#') {
					int end = start;

					while (end < rows[row].length() && rows[row].charAt(end) == '#') {
						end++;
					}

					shape.fill(x + start, y + row, x + end, y + row + 1, argb);
					start = end;
				}
			}
		}

		shape.draw(graphics, x, y, width, rows.length);
	}
}