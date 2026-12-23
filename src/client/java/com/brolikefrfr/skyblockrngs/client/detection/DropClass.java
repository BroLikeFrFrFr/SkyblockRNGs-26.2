package com.brolikefrfr.skyblockrngs.client.detection;

/** The title the game gives a drop. */
public enum DropClass {
	RARE("RARE DROP!", 0x55FFFF), VERY_RARE("VERY RARE DROP!", 0xAA00AA), CRAZY_RARE("CRAZY RARE DROP!", 0xFF55FF),
	INSANE("INSANE DROP!", 0xFF5555), RNGESUS("PRAY TO RNGESUS DROP!", 0xFF5555), INCARNATE("RNGESUS INCARNATE!", 0xFF5555);

	public final String title;
	public final int color;

	DropClass(String title, int color) {
		this.title = title;
		this.color = color;
	}

	public String shortTitle() {
		return title.replace(" DROP!", "").replace("!", "");
	}
}
