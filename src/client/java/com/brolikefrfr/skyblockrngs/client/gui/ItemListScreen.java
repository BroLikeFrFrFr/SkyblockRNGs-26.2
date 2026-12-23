package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import com.brolikefrfr.skyblockrngs.client.animation.CoinPopup;
import com.brolikefrfr.skyblockrngs.client.animation.Playback;
import com.brolikefrfr.skyblockrngs.client.commands.RngsCommands;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.rendering.text.TopLabel;
import com.brolikefrfr.skyblockrngs.client.sound.Sounds;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Every item with its picture. A click plays the reveal on top of the list, so many can be tried quickly. */
public final class ItemListScreen extends Screen {
	private static final int ROW = 25;

	private final Screen parent;
	private final Ui ui = new Ui();
	private String query = "";
	private String group = "All";
	private Playback playback;
	private CoinPopup coins;
	private long seed = System.nanoTime();
	private float k = 1;

	public ItemListScreen(Screen parent) {
		super(Component.literal("SkyblockRNGs items"));
		this.parent = parent;
	}

	private static String title(String name) {
		return name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
	}

	private void play(RngItem item) {
		coins = null;
		playback = new Playback(Drop.test(item), Config.get().styleFor(item).flatten(), seed += 31).quick(Config.get());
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
		list(w * 3 / 100, h * 4 / 100, w * 94 / 100, h * 92 / 100);
		ui.end();
		graphics.pose().popMatrix();
		reveal(graphics, settings);
	}

	private void list(int x, int y, int w, int h) {
		Shapes.panel(ui.g, x, y, w, h, 8, Theme.BACKGROUND, Theme.BORDER);
		String text = query.toLowerCase(Locale.ROOT).strip();
		List<RngItem> items = RngsCommands.group(group.toLowerCase(Locale.ROOT)).stream()
				.filter(i -> text.isEmpty() || (i.name() + " " + i.id()).toLowerCase(Locale.ROOT).contains(text)).toList();
		ui.big("Items", x + 10, y + 9, 1.3f, Theme.TEXT);
		ui.text("" + items.size(), x + 58, y + 13, Theme.MUTED);
		int right = x + w - 24;

		if (ui.icon("\u2715", "Close", right, y + 8, 16, Theme.MUTED)) {
			onClose();
		}

		ui.dropdown("Item group", group, RngsCommands.GROUPS.stream().map(ItemListScreen::title).toList(), right -= 106, y + 7, 100, 18, v -> group = v);
		ui.field("Find an item", query, "Find an item...", right - 146, y + 7, 140, 18, true, t -> query = t);

		int top = y + 32;
		int bottom = y + h - 20;
		int inner = w - 24;
		int columns = Math.max(1, inner / 165);
		int cell = inner / columns;
		int offset = ui.scrollArea("item list " + group, x + 8, top, w - 16, bottom - top, (items.size() + columns - 1) / columns * ROW);
		ui.clip(x + 8, top, w - 16, bottom - top);

		for (int i = 0; i < items.size(); i++) {
			int cy = top - offset + i / columns * ROW;

			if (ui.visible(cy, ROW)) {
				cell(items.get(i), x + 8 + i % columns * cell, cy, cell - 3);
			}
		}

		if (items.isEmpty()) {
			ui.text("Nothing found.", x + 12, top + 6, Theme.MUTED);
		}

		ui.unclip();
		boolean pack = ItemStacks.modelLoaded(net.minecraft.resources.Identifier.parse(Registry.find("divans_alloy").packModel()));
		ui.text(pack ? "Click an item to see its reveal. Hypixel's resource pack is loaded."
				: "Click an item to see its reveal. Items made with Hypixel's resource pack get their real look on SkyBlock.", x + 10, y + h - 14, w - 20, Theme.FAINT);
	}

	private void cell(RngItem item, int x, int y, int w) {
		boolean over = ui.hover(x, y, w, ROW - 2);
		Shapes.roundRect(ui.g, x, y, w, ROW - 2, 4, over ? Theme.HOVER : Theme.PANEL);
		ui.item(ItemStacks.of(item), x + 3, y + 3, 1);
		ui.text(item.name(), x + 23, y + 3, w - 27, 0xFF000000 | item.rarityColor());
		ui.text(item.chanceText(), x + 23, y + 13, w - 27, Theme.MUTED);
		ui.mark("play " + item.id(), x, y, w, ROW - 2);

		if (ui.clicked(x, y, w, ROW - 2)) {
			play(item);
		}
	}

	private void reveal(GuiGraphicsExtractor graphics, Values settings) {
		if (playback != null) {
			Playback playing = playback;
			playing.advance(Util.getMillis(), settings.num(Settings.SPEED), () -> {
				if (!settings.on(Settings.MUTE_TESTS)) {
					Sounds.play(playing.style);
				}
			});

			if (playing.finished()) {
				playback = null;
				coins = CoinPopup.after(playing, false);
			}
		}

		if (coins != null) {
			coins.advance(Util.getMillis());
			coins = coins.finished() ? null : coins;
		}

		if (playback == null && coins == null) {
			return;
		}

		graphics.nextStratum();
		graphics.fill(0, 0, width, height, 0xC0000000);
		graphics.pose().pushMatrix();
		graphics.pose().identity();

		if (playback != null) {
			playback.draw(graphics, 0, 0, width, height);
		} else {
			coins.draw(graphics, font, 1f / minecraft.getWindow().getGuiScale(), width, height);
		}

		TopLabel.draw(graphics, font, "TEST", width, height);
		graphics.pose().popMatrix();
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			ui.press();
		}

		return true;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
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
		if (ui.key(event)) {
			return true;
		}

		// Escape ends a running reveal first.
		if (event.key() == InputConstants.KEY_ESCAPE && (playback != null || coins != null)) {
			playback = null;
			coins = null;
			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** The running reveal, or null. For automated tests. */
	public Playback playing() {
		return playback;
	}

	/** Position of a control in interface pixels, or null when it is not visible. For automated tests. */
	public double[] locate(String label) {
		Ui.Rect r = ui.find(label);
		return r == null ? null : new double[] {(r.x() + r.w() / 2.0) * k, (r.y() + r.h() / 2.0) * k};
	}
}
