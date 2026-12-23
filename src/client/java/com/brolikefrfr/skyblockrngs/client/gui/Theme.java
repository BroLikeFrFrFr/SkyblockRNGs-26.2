package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Colours of the menu in the chosen style. Every style is dark, because item names keep their rarity colours. */
public final class Theme {
	/** Background, secondary, panel, hover, line, border, field, control, selected, accent, second accent, text, muted, faint. */
	private static final Map<String, int[]> PALETTES = new LinkedHashMap<>();
	public static final List<String> STYLES;

	static {
		PALETTES.put("Midnight", new int[] {0x101014, 0x17171D, 0x1D1D25, 0x272733, 0x2B2B38, 0x33333F, 0x16161D, 0x272733, 0x2C2838, 0xE79BFF, 0xA78BFA, 0xF5F5FA, 0xA4A4B4, 0x6C6C7C});
		PALETTES.put("SkyBlock", new int[] {0x14100A, 0x1D170E, 0x251D11, 0x34291A, 0x3A2E1B, 0x6B5122, 0x18130B, 0x3A2D18, 0x43331A, 0xFFC83D, 0xF29D1F, 0xFFF6E0, 0xC4B28C, 0x8A7A5A});
		PALETTES.put("Ocean", new int[] {0x08131B, 0x0D1C27, 0x122532, 0x1A3444, 0x1D3747, 0x26495C, 0x0B1922, 0x1A3444, 0x173F50, 0x5FE3F2, 0x35A9E0, 0xEEFAFF, 0x97B7C6, 0x5F7F8F});
		PALETTES.put("Crimson", new int[] {0x150A0C, 0x1E0F12, 0x271418, 0x381C22, 0x3B1F25, 0x5A2A33, 0x1A0C0F, 0x381C22, 0x47202A, 0xFF7A85, 0xE8475E, 0xFFF1F1, 0xC7A0A4, 0x8C666B});
		PALETTES.put("Blocks", new int[] {0x2B2B2B, 0x343434, 0x3E3E3E, 0x505050, 0x4A4A4A, 0x101010, 0x1C1C1C, 0x5A5A5A, 0x4C5A46, 0x8CE071, 0x5DAE43, 0xFFFFFF, 0xC4C4C4, 0x949494});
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
	public static int CONTROL;
	public static int SELECTED;
	public static int ACCENT;
	public static int ACCENT_2;
	public static int TEXT;
	public static int MUTED;
	public static int FAINT;
	/** Styles without rounded corners. */
	public static boolean square;

	static {
		use(STYLES.getFirst());
	}

	private Theme() {
	}

	public static void use(String style) {
		int[] c = PALETTES.getOrDefault(style, PALETTES.get(STYLES.getFirst()));
		BACKGROUND = 0xFF000000 | c[0];
		SECONDARY = 0xFF000000 | c[1];
		PANEL = 0xFF000000 | c[2];
		HOVER = 0xFF000000 | c[3];
		LINE = 0xFF000000 | c[4];
		BORDER = 0xFF000000 | c[5];
		FIELD = 0xFF000000 | c[6];
		CONTROL = 0xFF000000 | c[7];
		SELECTED = 0xFF000000 | c[8];
		ACCENT = 0xFF000000 | c[9];
		ACCENT_2 = 0xFF000000 | c[10];
		TEXT = 0xFF000000 | c[11];
		MUTED = 0xFF000000 | c[12];
		FAINT = 0xFF000000 | c[13];
		square = style.equals("SkyBlock") || style.equals("Blocks");
	}
}
