package com.brolikefrfr.skyblockrngs.client.gui.pages;

import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;

/** One page of the menu. */
public abstract class Page {
	/** Height of the contents in the last frame, for scrolling. */
	public int lastHeight;

	public abstract String title();

	/** Draws the page from {@code y} downwards. @return the height used */
	public abstract int draw(RngsScreen screen, Ui ui, int x, int y, int w);

	public boolean wantsPreview() {
		return true;
	}

	/** Whether the page edits the style of the chosen category or item. */
	public boolean usesScope() {
		return false;
	}
}
