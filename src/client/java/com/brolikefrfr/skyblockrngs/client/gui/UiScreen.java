package com.brolikefrfr.skyblockrngs.client.gui;

import org.lwjgl.glfw.GLFW;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A small screen with the controls, style and size of the menu. */
public abstract class UiScreen extends Screen {
	protected final Ui ui = new Ui();
	private final Screen parent;
	private float k = 1;

	protected UiScreen(String title, Screen parent) {
		super(Component.literal(title));
		this.parent = parent;
	}

	/** Draws everything, in menu pixels. */
	protected abstract void draw(int w, int h);

	/** How blurry the game looks behind this screen. */
	public int blur() {
		return Config.get().settings.integer(Settings.UI_BLUR);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		var window = minecraft.getWindow();
		Values settings = Config.get().settings;
		k = (float) RngsScreen.pixelScale(window.getWidth(), window.getHeight(), settings.str(Settings.UI_SCALE)) / window.getGuiScale();
		int w = (int) (width / k);
		int h = (int) (height / k);
		ui.animations = settings.on(Settings.UI_ANIMATIONS);
		graphics.pose().pushMatrix();
		graphics.pose().scale(k, k);
		ui.begin(graphics, (int) (mouseX / k), (int) (mouseY / k), w, h);
		draw(w, h);
		ui.end();
		graphics.pose().popMatrix();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			ui.press();
		} else if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			ui.pressRight();
		} else if (event.button() == GLFW.GLFW_MOUSE_BUTTON_MIDDLE) {
			ui.pressMiddle();
		}

		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			ui.release();
		}

		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		ui.scroll(scrollY);
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		ui.type(event.codepointAsString());
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return ui.key(event) || super.keyPressed(event);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Position of a control in interface pixels, or null when it is not visible. For automated tests. */
	public double[] locate(String label) {
		Ui.Rect r = ui.find(label);
		return r == null ? null : new double[] {(r.x() + r.w() / 2.0) * k, (r.y() + r.h() / 2.0) * k};
	}
}
