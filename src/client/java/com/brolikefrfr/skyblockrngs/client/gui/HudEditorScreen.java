package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.lwjgl.glfw.GLFW;

import com.brolikefrfr.skyblockrngs.client.animation.Playback;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.TextOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.misc.MiscHud;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Drag the item and every line of text to where they should be. Positions are stored relative to the screen, so
 * they fit every resolution and GUI scale.
 */
public final class HudEditorScreen extends Screen {
	private static final int GRID = 10;
	private static final float SNAP = 4;

	/**
	 * A movable part, in menu pixels. {@code text} is null for the item with everything attached to it, and for the displays
	 * from the page Miscellaneous, which are {@code hud}.
	 */
	private record Part(String name, TextOptions text, MiscHud.Part hud, float x, float y, float w, float h) {
		Option optionX() {
			return hud != null ? hud.x : text != null ? text.x : StyleOptions.POS_X;
		}

		Option optionY() {
			return hud != null ? hud.y : text != null ? text.y : StyleOptions.POS_Y;
		}

		Option optionSize() {
			return hud != null ? hud.size : text != null ? text.size : StyleOptions.ITEM_SIZE;
		}

		/** Null when it cannot be locked. */
		Option lock() {
			return hud != null ? null : text != null ? text.locked : StyleOptions.ITEM_LOCKED;
		}

		/** Where its options are read from. The displays do not belong to a style. */
		Values values(Values style) {
			return hud != null ? Config.get().settings : style;
		}
	}

	private final Screen parent;
	private final Scope scope;
	private final Config.Snapshot before = Config.get().snapshot();
	private final Ui ui = new Ui();
	private final RngItem item;
	private final Set<String> selected = new LinkedHashSet<>(List.of("Item"));
	private Playback playback;
	private boolean grid;
	private boolean snap = true;
	private boolean dragging;
	private float grabX;
	private float grabY;
	private float virtualW;
	private float virtualH;
	private float k = 1;
	private boolean guideX;
	private boolean guideY;
	private boolean control;

	public HudEditorScreen(Screen parent, Scope scope) {
		super(Component.literal("SkyblockRNGs HUD editor"));
		this.parent = parent;
		this.scope = scope;
		item = scope.item() != null ? scope.item() : Registry.find("warden_heart");
	}

	private float unit(Values style) {
		return virtualH / Playback.HEIGHT * style.num(StyleOptions.GROUP_SCALE);
	}

	private List<Part> parts(Values style) {
		float unit = unit(style);
		float centerX = virtualW * (0.5f + style.num(StyleOptions.POS_X));
		float centerY = virtualH * (0.5f + style.num(StyleOptions.POS_Y));
		float size = style.num(StyleOptions.ITEM_SIZE) * unit;
		List<Part> parts = new ArrayList<>();
		parts.add(new Part("Item", null, null, centerX - size / 2, centerY - size / 2, size, size));

		for (TextOptions text : StyleOptions.TEXTS) {
			if (style.on(text.enabled)) {
				var line = playback.lines().stream().filter(l -> l.options == text).findFirst();
				float w = (line.isPresent() ? line.get().width() : font.width(text.title) * style.num(text.size)) * unit;
				float h = 9 * style.num(text.size) * unit;
				boolean screen = style.str(text.anchor).equals("Screen");
				float x = (screen ? virtualW / 2 : centerX) + style.num(text.x) * unit;
				float y = (screen ? virtualH / 2 : centerY) + style.num(text.y) * unit;
				float left = switch (style.str(text.align)) {
					case "Left" -> x;
					case "Right" -> x - w;
					default -> x - w / 2;
				};
				parts.add(new Part(text.title, text, null, left, y - h / 2, w, h));
			}
		}

		for (MiscHud.Part hud : huds()) {
			Values settings = Config.get().settings;
			float[] area = MiscHud.size(font, hud);
			float w = area[0] * virtualH / Playback.HEIGHT;
			float h = area[1] * virtualH / Playback.HEIGHT;
			parts.add(new Part(hud.title, null, hud, virtualW * (0.5f + settings.num(hud.x)) - w / 2, virtualH * (0.5f + settings.num(hud.y)) - h / 2, w, h));
		}

		return parts;
	}

	/** The displays that are turned on. While the style of one item or category is edited, only that is shown. */
	private List<MiscHud.Part> huds() {
		return scope != Scope.GLOBAL ? List.of() : Stream.of(MiscHud.Part.values()).filter(p -> Config.get().settings.on(p.enabled)).toList();
	}

	private Values target(Part part) {
		return part.hud != null ? Config.get().settings : scope.target();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		graphics.fill(0, 0, width, height, minecraft.level == null ? 0xFF1A1A22 : 0x50000000);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		super.extractRenderState(graphics, mouseX, mouseY, delta);
		var window = minecraft.getWindow();
		k = (float) RngsScreen.pixelScale(window.getWidth(), window.getHeight(), "Auto") / window.getGuiScale();
		virtualW = width / k;
		virtualH = height / k;
		Values style = scope.resolved();
		Drop sample = Calculator.get().preview(item, true);
		playback = new Playback(sample.withLootshare(), style.flatten(), 42);
		playback.seek(playback.motion.appear + playback.motion.impact + playback.motion.display * 0.6f);
		ui.begin(graphics, (int) (mouseX / k), (int) (mouseY / k), (int) virtualW, (int) virtualH);
		graphics.pose().pushMatrix();
		graphics.pose().scale(k, k);

		if (grid) {
			drawGrid(style);
		}

		graphics.pose().pushMatrix();
		graphics.pose().identity();
		playback.draw(graphics, 0, 0, width, height);
		graphics.nextStratum();
		huds().forEach(hud -> MiscHud.draw(graphics, font, hud, width, height, true));
		graphics.pose().popMatrix();
		graphics.nextStratum();
		List<Part> parts = parts(style);
		move(style, parts);

		if (dragging && guideX) {
			graphics.fill((int) virtualW / 2, 0, (int) virtualW / 2 + 1, (int) virtualH, 0xC0E79BFF);
		}

		if (dragging && guideY) {
			graphics.fill(0, (int) virtualH / 2, (int) virtualW, (int) virtualH / 2 + 1, 0xC0E79BFF);
		}

		for (Part part : parts) {
			boolean chosen = selected.contains(part.name);
			int color = locked(style, part) ? Theme.ERROR : chosen ? Theme.ACCENT : 0x80FFFFFF;
			ui.g.outline((int) part.x - 2, (int) part.y - 2, (int) part.w + 4, (int) part.h + 4, color);
			ui.mark("part " + part.name, (int) part.x, (int) part.y, (int) part.w, (int) part.h);

			if (part.text != null && playback.lines().stream().noneMatch(l -> l.options == part.text)) {
				ui.centered(part.name, (int) part.x, (int) (part.y + part.h / 2 - 4), (int) part.w, 0xB0FFFFFF);
			}
		}

		toolbar(style, parts);
		ui.end();
		graphics.pose().popMatrix();
	}

	private void drawGrid(Values style) {
		float step = GRID * unit(style);

		for (float x = virtualW / 2 % step; x < virtualW; x += step) {
			ui.g.fill((int) x, 0, (int) x + 1, (int) virtualH, 0x18FFFFFF);
		}

		for (float y = virtualH / 2 % step; y < virtualH; y += step) {
			ui.g.fill(0, (int) y, (int) virtualW, (int) y + 1, 0x18FFFFFF);
		}
	}

	private static boolean locked(Values style, Part part) {
		return part.lock() != null && style.on(part.lock());
	}

	private int panelX() {
		return (int) virtualW / 2 - 180;
	}

	private void move(Values style, List<Part> parts) {
		boolean overPanel = ui.mouseY > virtualH - 50 && ui.mouseX > panelX() && ui.mouseX < panelX() + 360;

		if (!overPanel && ui.clicked(0, 0, (int) virtualW, (int) virtualH)) {
			Part hit = null;

			for (Part part : parts) {
				if (new Ui.Rect((int) part.x - 2, (int) part.y - 2, (int) part.w + 4, (int) part.h + 4).has(ui.mouseX, ui.mouseY)) {
					hit = part;
				}
			}

			if (hit == null) {
				selected.clear();
			} else {
				if (!control && !selected.contains(hit.name)) {
					selected.clear();
				}

				selected.add(hit.name);
				dragging = true;
				grabX = ui.mouseX;
				grabY = ui.mouseY;
			}
		}

		if (!ui.held) {
			dragging = false;
			return;
		}

		if (dragging) {
			float dx = ui.mouseX - grabX;
			float dy = ui.mouseY - grabY;
			nudge(style, parts, dx, dy, snap);
			grabX = ui.mouseX;
			grabY = ui.mouseY;
		}
	}

	private float restX;
	private float restY;

	/** Moves everything that is selected and not locked, by menu pixels. */
	private void nudge(Values style, List<Part> parts, float dx, float dy, boolean snapping) {
		float unit = unit(style);
		guideX = false;
		guideY = false;
		restX += dx;
		restY += dy;
		float leftX = 0;
		float leftY = 0;

		for (Part part : parts) {
			if (!selected.contains(part.name) || locked(style, part)) {
				continue;
			}

			// Text attached to the item already moves along with it.
			if (part.text != null && selected.contains("Item") && !style.on(StyleOptions.ITEM_LOCKED) && style.str(part.text.anchor).equals("Item")) {
				continue;
			}

			Option optionX = part.optionX();
			Option optionY = part.optionY();
			Values target = target(part);
			float scaleX = part.text == null ? virtualW : unit;
			float scaleY = part.text == null ? virtualH : unit;
			float x = part.values(style).num(optionX) * scaleX + restX;
			float y = part.values(style).num(optionY) * scaleY + restY;

			float wantedX = x;
			float wantedY = y;

			if (snapping && selected.size() == 1) {
				if (Math.abs(x) < SNAP) {
					guideX = true;
					x = 0;
				}

				if (Math.abs(y) < SNAP && part.text == null) {
					guideY = true;
					y = 0;
				}

				if (grid && !guideX) {
					x = Math.round(x / (GRID * unit)) * GRID * unit;
				}

				if (grid && !guideY) {
					y = Math.round(y / (GRID * unit)) * GRID * unit;
				}

				leftX = wantedX - x;
				leftY = wantedY - y;
			}

			target.set(optionX, (double) (x / scaleX));
			target.set(optionY, (double) (y / scaleY));
		}

		// While snapped, the rest of the movement is kept so that a longer pull lets go again.
		restX = leftX;
		restY = leftY;
	}

	private void toolbar(Values style, List<Part> parts) {
		int x = panelX();
		int y = (int) virtualH - 48;
		Shapes.panel(ui.g, x, y, 360, 42, 6, Theme.BACKGROUND, Theme.BORDER);
		Part part = parts.stream().filter(p -> selected.contains(p.name)).findFirst().orElse(null);

		if (part == null) {
			ui.text("Click something to select it. Hold Ctrl to select several.", x + 8, y + 8, 344, Theme.MUTED);
		} else {
			ui.text(selected.size() > 1 ? selected.size() + " selected" : part.name, x + 8, y + 8, 84, Theme.ACCENT);
			number(style, part, part.optionX(), "X", x + 94, y + 4);
			number(style, part, part.optionY(), "Y", x + 150, y + 4);
			number(style, part, part.optionSize(), "Size", x + 206, y + 4);
			Option lock = part.lock();

			if (lock != null && ui.button(style.on(lock) ? "Unlock" : "Lock", x + 278, y + 4, 38, 15)) {
				scope.target().set(lock, !style.on(lock));
			}

			if (ui.icon("\u21BA", "Reset position", x + 320, y + 4, 15, Theme.ACCENT)) {
				List.of(part.optionX(), part.optionY(), part.optionSize()).forEach(target(part)::unset);
			}
		}

		if (ui.button(grid ? "Grid on" : "Grid off", x + 6, y + 23, 54, 15, false, "Lines every 10 units.")) {
			grid = !grid;
		}

		if (ui.button(snap ? "Snap on" : "Snap off", x + 63, y + 23, 54, 15, false, "Sticks to the centre, and to the grid when it is visible.")) {
			snap = !snap;
		}

		if (ui.button("Default layout", x + 120, y + 23, 80, 15, false, "Puts every position back.")) {
			ui.confirm("Put every position and size back?", "Reset", () -> {
				Values target = scope.target();
				List.of(StyleOptions.POS_X, StyleOptions.POS_Y, StyleOptions.ITEM_SIZE, StyleOptions.GROUP_SCALE, StyleOptions.ITEM_LOCKED).forEach(target::unset);
				huds().forEach(p -> List.of(p.x, p.y, p.size).forEach(Config.get().settings::unset));
				StyleOptions.TEXTS.forEach(t -> List.of(t.x, t.y, t.size, t.anchor, t.align, t.locked).forEach(target::unset));
			});
		}

		if (ui.button("Cancel", x + 236, y + 23, 54, 15)) {
			Config.get().restore(before);
			minecraft.gui.setScreen(parent);
		}

		if (ui.button("Done", x + 293, y + 23, 60, 15, true, "Arrow keys move the selection. Hold Shift for bigger and Alt for finer steps.")) {
			onClose();
		}
	}

	private void number(Values style, Part part, Option option, String label, int x, int y) {
		int labelW = font.width(label) + 4;
		ui.text(label, x, y + 4, Theme.MUTED);
		ui.field("hud " + option.id, OptionRow.number(part.values(style).num(option)), "", x + labelW, y, 50 - labelW + (label.equals("Size") ? 18 : 0), 15, false, text -> {
			try {
				target(part).set(option, Double.parseDouble(text.strip()));
			} catch (NumberFormatException e) {
				return;
			}
		});
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		control = event.hasControlDownWithQuirk();

		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			restX = 0;
			restY = 0;
			ui.press();
		}

		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		ui.release();
		return true;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		ui.type(event.codepointAsString());
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (ui.key(event)) {
			return true;
		}

		int dx = event.isLeft() ? -1 : event.isRight() ? 1 : 0;
		int dy = event.isUp() ? -1 : event.isDown() ? 1 : 0;

		if ((dx != 0 || dy != 0) && playback != null) {
			Values style = scope.resolved();
			float step = unit(style) * (event.hasShiftDown() ? 10 : event.hasAltDown() ? 0.25f : 1);
			nudge(style, parts(style), dx * step, dy * step, false);
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		if (parent instanceof RngsScreen menu) {
			// The menu saves, so that the change can still be undone there.
			menu.changed();
		} else {
			Config.get().save();
		}

		minecraft.gui.setScreen(parent);
	}

	/** For automated tests. */
	public double[] locate(String label) {
		Ui.Rect r = ui.find(label);
		return r == null ? null : new double[] {(r.x() + r.w() / 2.0) * k, (r.y() + r.h() / 2.0) * k};
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
