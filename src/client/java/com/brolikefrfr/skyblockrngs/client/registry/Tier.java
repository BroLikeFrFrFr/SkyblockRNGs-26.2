package com.brolikefrfr.skyblockrngs.client.registry;

/** SkyBlock item rarities and the colours the game uses for them. Ordered as in pet IDs. */
public enum Tier {
	COMMON(0xFFFFFF), UNCOMMON(0x55FF55), RARE(0x5555FF), EPIC(0xAA00AA), LEGENDARY(0xFFAA00), MYTHIC(0xFF55FF),
	DIVINE(0x55FFFF), SPECIAL(0xFF5555), VERY_SPECIAL(0xFF5555), ULTIMATE(0xAA0000);

	public final int color;

	Tier(int color) {
		this.color = color;
	}

	/** Very Special has the colour of Special, which comes first. */
	public static Tier byColor(int rgb) {
		for (Tier tier : values()) {
			if (tier.color == rgb) {
				return tier;
			}
		}

		return null;
	}

	public String title() {
		return this == VERY_SPECIAL ? "Very Special" : name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT);
	}
}
