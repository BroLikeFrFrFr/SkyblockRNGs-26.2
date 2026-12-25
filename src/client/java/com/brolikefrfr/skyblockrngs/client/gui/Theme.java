package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Colours of the menu in the chosen style. No style is bright, because item names keep their rarity colours. */
public final class Theme {
	/** Background, secondary, panel, hover, line, border, field, control, selected, accent, second accent, text, muted, faint. */
	private static final Map<String, int[]> PALETTES = new LinkedHashMap<>();
	public static final List<String> STYLES;

	static {
		PALETTES.put("Midnight", new int[] {0x101014, 0x17171D, 0x1D1D25, 0x272733, 0x2B2B38, 0x33333F, 0x16161D, 0x272733, 0x2C2838, 0xE79BFF, 0xA78BFA, 0xF5F5FA, 0xA4A4B4, 0x6C6C7C});
		PALETTES.put("Ocean", new int[] {0x08131B, 0x0D1C27, 0x122532, 0x1A3444, 0x1D3747, 0x26495C, 0x0B1922, 0x1A3444, 0x173F50, 0x5FE3F2, 0x35A9E0, 0xEEFAFF, 0x97B7C6, 0x5F7F8F});
		PALETTES.put("Slate", new int[] {0x2A2D34, 0x30343C, 0x373B45, 0x424753, 0x424753, 0x4C5260, 0x23262C, 0x454A57, 0x454D5D, 0x9CC0E2, 0x7BA3CC, 0xF1F3F6, 0xB6BCC8, 0x8A91A0});
		PALETTES.put("Sage", new int[] {0x272D29, 0x2D342F, 0x343C36, 0x3F4942, 0x3F4942, 0x4A554D, 0x202521, 0x424D45, 0x435147, 0xB4D3A6, 0x8DB383, 0xF1F5EF, 0xB6C0B5, 0x869286});
		PALETTES.put("Mocha", new int[] {0x2F2A27, 0x36302C, 0x3E3733, 0x4B423D, 0x4B423D, 0x584E48, 0x272320, 0x4D443F, 0x57493F, 0xE6BE98, 0xCB9D72, 0xF7F2ED, 0xC6BAB0, 0x978A7E});
		// See-through, so its background and cards have an opacity. Lists and text fields are always solid.
		PALETTES.put("Glass", new int[] {0xA8191C22, 0x40101318, 0x24FFFFFF, 0x3DFFFFFF, 0x33FFFFFF, 0xFF2E333E, 0x20242C, 0x48FFFFFF, 0x4DB9D4FF, 0xBFD9FF, 0x93B8EA, 0xFFFFFF, 0xD0D5DE, 0xA6ADBA});
		STYLES = List.copyOf(PALETTES.keySet());
	}

	public static final int SUCCESS = 0xFF74E6A0;
	public static final int WARNING = 0xFFFFC66D;
	public static final int ERROR = 0xFFFF737D;

	public static int BACKGROUND;
	public static int SECONDARY;
	public static int PANEL;
	public static int HOVER;
	public static int LINE;
	public static int BORDER;
	/** Inside of text fields and lists. */
	public static int FIELD;
	/** A list under the mouse. Never see-through. */
	public static int FIELD_HOVER;
	public static int CONTROL;
	public static int SELECTED;
	public static int ACCENT;
	public static int ACCENT_2;
	public static int TEXT;
	public static int MUTED;
	public static int FAINT;
	/** The bar that shows how far a list is scrolled. */
	public static int SCROLL;

	static {
		use(STYLES.getFirst());
	}

	private Theme() {
	}

	/** Colours without an opacity are solid. */
	private static int solid(int color) {
		return color >>> 24 == 0 ? 0xFF000000 | color : color;
	}

	public static void use(String style) {
		int[] c = PALETTES.getOrDefault(style, PALETTES.get(STYLES.getFirst()));
		BACKGROUND = solid(c[0]);
		SECONDARY = solid(c[1]);
		PANEL = solid(c[2]);
		HOVER = solid(c[3]);
		LINE = solid(c[4]);
		BORDER = solid(c[5]);
		FIELD = solid(c[6]);
		FIELD_HOVER = HOVER >>> 24 == 0xFF ? HOVER : BORDER;
		CONTROL = solid(c[7]);
		SELECTED = solid(c[8]);
		ACCENT = solid(c[9]);
		ACCENT_2 = solid(c[10]);
		TEXT = solid(c[11]);
		MUTED = solid(c[12]);
		FAINT = solid(c[13]);
		SCROLL = style.equals("Midnight") || style.equals("Ocean") ? 0xFF444456 : FAINT;
	}
}
