package com.brolikefrfr.skyblockrngs.client.rendering.text;

import com.brolikefrfr.skyblockrngs.client.animation.easing.Easing;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.TextOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.util.Colors;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** One line of text with its entrance, colours and outline. Widths are measured once, not every frame. */
public final class TextLine {
	private static final float FADE = 220;

	public final TextOptions options;
	private final Values style;
	private final Drop drop;
	private final Component[] letters;
	private final float[] offsets;
	private final float width;
	private final boolean contrast;

	public TextLine(TextOptions options, Values style, Drop drop, String text, Font font) {
		this.options = options;
		this.style = style;
		this.drop = drop;
		boolean bold = style.on(options.bold);
		boolean whole = !perLetter() && style.num(options.spacing) == 0 && !style.str(options.entrance).equals("Typewriter");
		int[] codes = whole ? new int[0] : text.codePoints().toArray();
		letters = new Component[whole ? 1 : codes.length];
		offsets = new float[letters.length];
		float x = 0;

		for (int i = 0; i < letters.length; i++) {
			letters[i] = Component.literal(whole ? text : Character.toString(codes[i])).withStyle(s -> bold ? s.withColor(ChatFormatting.WHITE).withBold(true) : s);
			offsets[i] = x;
			x += font.width(letters[i]) + style.num(options.spacing);
		}

		width = Math.max(1, x - style.num(options.spacing) - 1);
		float light = Colors.luminance(baseColor());
		// Dye names in dull, dark or very bright colours are hard to read against the game without an edge.
		contrast = autoColor() && drop.isDye() && (light < 0.45f || light > 0.88f);
	}

	public boolean follows() {
		return style.on(options.follow);
	}

	private boolean autoColor() {
		String mode = style.str(options.colorMode);
		return mode.equals("Auto") || mode.equals("Dye gradient");
	}

	private boolean perLetter() {
		String mode = style.str(options.colorMode);
		return mode.equals("Gradient") || mode.equals("Rainbow") || mode.equals("Dye gradient");
	}

	private int baseColor() {
		return switch (style.str(options.colorMode)) {
			case "Auto", "Dye gradient" -> drop.accentColor();
			case "Drop rarity" -> drop.titleColor();
			default -> style.color(options.color);
		};
	}

	private int letterColor(float position, float time) {
		float move = time / 1000 * style.num(options.colorSpeed);
		return switch (style.str(options.colorMode)) {
			case "Rainbow" -> Colors.hsv(position - move, 0.6f, 1);
			case "Gradient" -> Colors.mix(style.color(options.color), style.color(options.color2), wave(position + move));
			case "Dye gradient" -> Colors.mix(drop.accentColor(), Colors.partner(drop.accentColor()), wave(position + move));
			default -> baseColor();
		};
	}

	/** Goes from 0 to 1 and back, so that a moving gradient has no hard edge. */
	private static float wave(float t) {
		float part = t - 2 * (float) Math.floor(t / 2);
		return part <= 1 ? part : 2 - part;
	}

	/** Height in units for the layout and the HUD editor. */
	public float height() {
		return 9 * style.num(options.size);
	}

	public float width() {
		return width * style.num(options.size);
	}

	/**
	 * @param pixel size of one real screen pixel in interface pixels; text is snapped to it to stay sharp
	 * @param exitStart when the item begins to leave
	 * @param itemScale current size of the item, for lines that move with it
	 * @param space longest a line may be; longer ones are made smaller
	 */
	public void draw(GuiGraphicsExtractor graphics, Font font, float x, float y, float unit, float pixel, float time, float exitStart, float exitLength, float opacity,
			float itemScale, float itemOpacity, float space) {
		boolean follow = follows();
		float start = style.num(StyleOptions.TEXT_AT) + style.num(options.delay);
		float in = Easing.progress(time, start, FADE);
		float end = style.num(options.duration) > 0 ? Math.min(exitStart, start + style.num(options.duration)) : exitStart;
		float out = Easing.progress(time, end, Math.max(60, exitLength * 0.6f));

		if (follow) {
			in = 1;
			out = 0;
		} else if (time < start || out >= 1) {
			return;
		}

		String entrance = style.str(options.entrance);
		String exit = style.str(options.exit);
		float alpha = opacity * style.num(options.opacity) * (follow ? itemOpacity : 1);
		float scale = follow ? itemScale : 1;
		float shift = 0;

		switch (follow ? "None" : entrance) {
			case "Pop" -> {
				alpha *= in;
				scale = Math.max(0.01f, Easing.ease("Back out", in));
			}
			case "Slide up" -> {
				alpha *= in;
				shift = 12 * (1 - Easing.ease("Cubic out", in));
			}
			case "Slide down" -> {
				alpha *= in;
				shift = -12 * (1 - Easing.ease("Cubic out", in));
			}
			case "Fade" -> alpha *= in;
			default -> {
			}
		}

		switch (follow ? "None" : exit) {
			case "Shrink" -> scale *= 1 - Easing.ease("Cubic in", out);
			case "Slide up" -> {
				alpha *= 1 - out;
				shift -= 14 * out;
			}
			case "Fade" -> alpha *= 1 - out;
			default -> alpha *= out > 0 ? 0 : 1;
		}

		if (alpha < 0.02f || scale <= 0.01f) {
			return;
		}

		float letter = style.num(options.size) * unit;
		letter = Math.max(1, Math.round(letter / pixel)) * pixel;
		letter = Math.min(letter, space / width) * scale;
		float left = switch (style.str(options.align)) {
			case "Left" -> 0;
			case "Right" -> -width;
			default -> -width / 2;
		};
		graphics.pose().pushMatrix();

		if (follow) {
			graphics.pose().translate(x, y);
		} else {
			graphics.pose().translate(Math.round(x / pixel) * pixel, Math.round((y + shift * unit) / pixel) * pixel);
		}

		int shown = !follow && entrance.equals("Typewriter") ? Math.min(letters.length, (int) ((time - start) / 28) + 1) : letters.length;
		paint(graphics, font, letter, left, shown, time, alpha);
		graphics.pose().popMatrix();
	}

	/** Width in letters of normal size. */
	public float letterWidth() {
		return width;
	}

	/** Draws the line centred on a point in its colours, without its timing and entrance. */
	public void plain(GuiGraphicsExtractor graphics, Font font, float x, float y, float letter, float time, float alpha) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		paint(graphics, font, letter, -width / 2, letters.length, time, alpha);
		graphics.pose().popMatrix();
	}

	private void paint(GuiGraphicsExtractor graphics, Font font, float letter, float left, int shown, float time, float alpha) {
		graphics.pose().scale(letter, letter);
		graphics.pose().translate(left, -4);
		boolean outline = style.on(options.outline) || contrast;
		int edge = contrast ? Colors.luminance(baseColor()) < 0.18f ? 0xFFE8E8F0 : 0xFF101014 : style.color(options.outlineColor);

		if (outline) {
			for (int side = 0; side < 8; side++) {
				float dx = side % 4 == 0 ? 0 : side < 4 ? 1 : -1;
				float dy = (side + 2) % 4 == 0 ? 0 : side > 2 && side < 6 ? 1 : -1;
				letters(graphics, font, shown, dx, dy, time, Colors.fade(edge, alpha), false);
			}
		}

		letters(graphics, font, shown, 0, 0, time, Colors.alpha(baseColor(), alpha), style.on(options.shadow) && !outline);
	}

	private void letters(GuiGraphicsExtractor graphics, Font font, int shown, float dx, float dy, float time, int color, boolean shadow) {
		boolean colored = perLetter() && dx == 0 && dy == 0;

		for (int i = 0; i < shown; i++) {
			int argb = colored ? Colors.alpha(letterColor(offsets[i] / width, time), (color >>> 24) / 255f) : color;
			graphics.pose().pushMatrix();
			graphics.pose().translate(offsets[i] + dx, dy);
			graphics.text(font, letters[i], 0, 0, argb, shadow);
			graphics.pose().popMatrix();
		}
	}
}
