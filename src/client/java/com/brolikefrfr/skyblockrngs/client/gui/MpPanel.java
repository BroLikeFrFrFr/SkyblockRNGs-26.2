package com.brolikefrfr.skyblockrngs.client.gui;

import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Upgrade;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Way;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/**
 * The next best Magical Power next to the open accessory bag. It stays the same while the player turns pages. A click on an
 * accessory opens the Auction House, the Bazaar or its recipe. Clicks never reach the bag.
 */
public final class MpPanel {
	private static final int CHEST = 176;
	private static final int ROW = 27;
	private static final int HERO = 98;
	private static final MpList LIST = new MpList();
	private static Ui ui;
	private static float k = 1;
	/** Where it was drawn, in menu pixels. */
	private static Ui.Rect area;
	private static boolean pressed;

	private MpPanel() {
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!AccessoryBag.isBag(screen)) {
				return;
			}

			area = null;
			pressed = false;
			ScreenEvents.afterForeground(screen).register((s, graphics, mouseX, mouseY, delta) -> draw(s, graphics, mouseX, mouseY));
			ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
				pressed = over(event.x(), event.y());

				if (pressed && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
					ui.press();
				} else if (pressed && event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
					ui.pressRight();
				} else if (pressed && event.button() == InputConstants.MOUSE_BUTTON_MIDDLE) {
					ui.pressMiddle();
				}

				return !pressed;
			});
			ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> {
				boolean mine = pressed;
				pressed = false;

				if (ui != null) {
					ui.release();
				}

				return !mine;
			});
			ScreenMouseEvents.allowMouseDrag(screen).register((s, event, x, y) -> !pressed);
			ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, across, amount) -> {
				if (over(x, y)) {
					ui.scroll(amount);
					return false;
				}

				return true;
			});
		});
	}

	private static boolean over(double x, double y) {
		return ui != null && area != null && area.has(x / k, y / k);
	}

	/** Where it is, in interface pixels: x, y, width and height. Null when it is not shown. For automated tests. */
	public static double[] area() {
		return area == null ? null : new double[] {area.x() * k, area.y() * k, area.w() * k, area.h() * k};
	}

	public static double[] locate(String label) {
		Ui.Rect r = area == null ? null : ui.find(label);
		return r == null ? null : new double[] {(r.x() + r.w() / 2.0) * k, (r.y() + r.h() / 2.0) * k};
	}

	private static void draw(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		Values settings = Config.get().settings;
		String side = settings.str(Settings.MP_SIDE);

		if (side.equals("Off")) {
			area = null;
			return;
		}

		ui = ui == null ? new Ui() : ui;
		var window = Minecraft.getInstance().getWindow();
		int space = (screen.width - CHEST) / 2;
		k = (float) RngsScreen.pixelScale(window.getWidth(), window.getHeight(), settings.str(Settings.UI_SCALE)) / window.getGuiScale();
		// Smaller when there is little space next to the chest.
		k = Math.min(k, Math.max(k * 0.5f, space / 216f));
		int sw = (int) (screen.width / k);
		int sh = (int) (screen.height / k);
		int w = Math.min(250, (int) (space / k) - 12);
		int h = Math.min(330, sh - 12);

		if (w < 120) {
			area = null;
			return;
		}

		// Next to the chest, not at the edge of the screen.
		int x = side.equals("Right") ? (int) ((space + CHEST) / k) + 6 : (int) (space / k) - w - 6;
		area = new Ui.Rect(x, (sh - h) / 2, w, h);
		ui.animations = settings.on(Settings.UI_ANIMATIONS);
		graphics.pose().pushMatrix();
		graphics.pose().scale(k, k);
		ui.begin(graphics, (int) (mouseX / k), (int) (mouseY / k), sw, sh);
		LIST.refresh();
		content(x, area.y(), w, h);
		ui.end();
		graphics.pose().popMatrix();
	}

	private static void content(int x, int y, int w, int h) {
		AccessoryBag bag = AccessoryBag.INSTANCE;
		Shapes.window(ui.g, x, y, w, h, 7, Theme.BACKGROUND, Theme.BORDER);
		ui.text("Next best MP", x + 9, y + 9, Theme.TEXT);
		MpList.pages(ui, x + w - 7, y + 6);
		int at = y + 24;
		ui.text(MpList.mp(LIST.power) + (bag.complete() ? "" : " so far"), x + 9, at, w - 18, Theme.ACCENT);
		at += 12;

		if (!bag.complete()) {
			at += ui.paragraph(MpList.left(), x + 9, at, w - 18, Theme.WARNING) + 2;
		}

		if (LIST.upgrades.isEmpty()) {
			ui.paragraph(bag.complete() ? "There is nothing left to get." : "Reading your bag...", x + 9, at + 4, w - 18, Theme.MUTED);
			return;
		}

		hero(LIST.upgrades.getFirst(), x + 6, at + 2, w - 12);
		int top = at + HERO + 6;
		int bottom = y + h - 6;
		int offset = ui.scrollArea("mp panel", x + 6, top, w - 12, bottom - top, (LIST.upgrades.size() - 1) * ROW);
		ui.clip(x + 6, top, w - 12, bottom - top);

		for (int i = 1; i < LIST.upgrades.size(); i++) {
			int cy = top - offset + (i - 1) * ROW;

			if (ui.visible(cy, ROW)) {
				row(LIST.upgrades.get(i), x + 6, cy, w - 19);
			}
		}

		ui.unclip();
	}

	private static void hero(Upgrade u, int x, int y, int w) {
		Way best = u.best();
		Shapes.roundRect(ui.g, x, y, w, HERO, 5, Theme.PANEL);
		Shapes.roundRect(ui.g, x, y + 5, 2, HERO - 10, 1, MpList.color(best));
		ui.item(MpList.picture(best), x + 7, y + 6, 1.75f);
		ui.text(best.name(), x + 41, y + 7, w - 46, MpList.color(best));
		int tag = MpList.tag(ui, best, x + 41, y + 20);
		ui.text("+" + best.gain() + " MP", x + 46 + tag, y + 22, Theme.ACCENT);
		ui.text(best.coins() == null ? MpList.coins(best) : MpList.coins(best) + " coins, " + MpList.each(best), x + 8, y + 40, w - 14, Theme.TEXT);
		StringBuilder others = new StringBuilder();
		u.ways().stream().skip(1).forEach(way -> others.append(others.isEmpty() ? "" : ", ").append(way.kind().title).append(" ").append(MpList.coins(way)));
		ui.text(others.toString(), x + 8, y + 52, w - 14, Theme.FAINT);
		ui.clip(x, y, w, HERO - 3);
		ui.paragraph(MpList.verdict(u), x + 8, y + 65, w - 14, Theme.SUCCESS);
		ui.unclip();
		ui.tip(x, y, w, HERO, MpList.tip(u));
		ui.mark("best", x, y, w, HERO);
		click(best, x, y, w, HERO);
	}

	private static void row(Upgrade u, int x, int y, int w) {
		Way best = u.best();
		Shapes.roundRect(ui.g, x, y, w, ROW - 2, 4, ui.hover(x, y, w, ROW - 2) ? Theme.HOVER : Theme.PANEL);
		ui.item(MpList.picture(best), x + 4, y + 4, 1);
		String gain = "+" + best.gain();
		ui.text(gain, x + w - 5 - ui.font.width(gain), y + 4, Theme.ACCENT);
		ui.text(best.name(), x + 25, y + 4, w - 36 - ui.font.width(gain), MpList.color(best));
		String kind = MpList.title(best);
		ui.text(kind, x + 25, y + 14, MpList.color(best.kind()));
		ui.text(best.coins() == null ? "" : MpList.coins(best), x + 29 + ui.font.width(kind), y + 14, w - 34 - ui.font.width(kind), Theme.MUTED);
		ui.tip(x, y, w, ROW - 2, MpList.tip(u));
		click(best, x, y, w, ROW - 2);
	}

	/** Not while an item is on the cursor, because opening another menu would drop it somewhere. */
	private static void click(Way way, int x, int y, int w, int h) {
		var player = Minecraft.getInstance().player;

		if (player != null && player.containerMenu.getCarried().isEmpty()) {
			MpList.click(ui, way, x, y, w, h);
		}
	}
}
