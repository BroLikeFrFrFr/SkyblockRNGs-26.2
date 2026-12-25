package com.brolikefrfr.skyblockrngs.client.gui;

import com.brolikefrfr.skyblockrngs.client.util.Colors;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Two see-through buttons on a very blurry view of the game, one for each checklist. */
public final class ChecklistMenuScreen extends UiScreen {
	private static final int W = 130;
	private static final int H = 44;
	private static final int GAP = 12;

	public ChecklistMenuScreen(Screen parent) {
		super("Checklists", parent);
	}

	@Override
	public int blur() {
		return 20;
	}

	/** Only the blur, without the usual dark menu background. */
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		if (minecraft.level == null) {
			super.extractBackground(graphics, mouseX, mouseY, delta);
		} else {
			extractBlurredBackground(graphics);
		}
	}

	@Override
	protected void draw(int w, int h) {
		int x = (w - 2 * W - GAP) / 2;
		int y = (h - H) / 2;
		button("Checklist", false, x, y);
		button("Unique checklist", true, x + W + GAP, y);
	}

	private void button(String label, boolean unique, int x, int y) {
		float t = ui.ease(label, ui.hover(x, y, W, H));
		Shapes.window(ui.g, x, y, W, H, 8, Colors.mix(0x26FFFFFF, 0x4DFFFFFF, t), Colors.mix(0x4DFFFFFF, 0x99FFFFFF, t));
		ui.g.centeredText(ui.font, label, x + W / 2, y + (H - 8) / 2, 0xFFFFFFFF);
		ui.mark(label, x, y, W, H);

		if (ui.clicked(x, y, W, H)) {
			minecraft.gui.setScreen(new ChecklistScreen(this, unique));
		}
	}
}
