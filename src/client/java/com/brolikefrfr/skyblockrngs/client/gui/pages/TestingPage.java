package com.brolikefrfr.skyblockrngs.client.gui.pages;

import java.util.List;

import com.brolikefrfr.skyblockrngs.client.animation.AnimationQueue;
import com.brolikefrfr.skyblockrngs.client.animation.TestRun;
import com.brolikefrfr.skyblockrngs.client.commands.RngsCommands;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.gui.Calculator;
import com.brolikefrfr.skyblockrngs.client.gui.ItemListScreen;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.gui.components.OptionRow;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

/** The first page: the main switch, and everything that can be tested. */
public final class TestingPage extends Page {
	@Override
	public String title() {
		return "Testing";
	}

	@Override
	public int draw(RngsScreen screen, Ui ui, int x, int y, int w) {
		Config config = Config.get();
		boolean on = config.settings.on(Settings.ENABLED);
		ui.card(x, y, w, 34);
		ui.text(on ? "SkyblockRNGs is on" : "SkyblockRNGs is off", x + 8, y + 7, on ? Theme.SUCCESS : Theme.ERROR);
		ui.text("Style: " + config.preset + (config.style.isEmpty() ? "" : " (changed)"), x + 8, y + 19, w - 50, Theme.MUTED);

		if (ui.toggle("Master switch", on, x + w - 34, y + 11)) {
			config.settings.set(Settings.ENABLED, !on);
			screen.changed();
		}

		int at = y + 41;
		at += ui.paragraph("Tests say TEST at the top of the screen and are never added to your history.", x + 2, at, w - 4, Theme.MUTED) + 6;

		if (ui.button("Open the item list", x, at, w, 18, true, "Every item with its picture. Click one to see its reveal.")) {
			screen.client().gui.setScreen(new ItemListScreen(screen));
			return at - y;
		}

		at += 26;
		RngItem item = screen.preview.item();
		ui.text(item.name(), x + 2, at, w, 0xFF000000 | item.rarityColor());
		at += 12;
		int bw = (w - 8) / 3;

		if (ui.button("Normal", x, at, bw, 18, true, "")) {
			screen.playOnScreen(Calculator.test(item), null);
			return at - y;
		}

		if (ui.button("Loot share", x + bw + 4, at, bw, 18)) {
			screen.playOnScreen(Calculator.test(item).withLootshare(), null);
			return at - y;
		}

		if (ui.button("RNG Meter", x + 2 * (bw + 4), at, bw, 18)) {
			screen.playOnScreen(Calculator.test(item).withMeter(), null);
			return at - y;
		}

		at += 22;
		int half = (w - 4) / 2;

		if (ui.button("Doubled", x, at, half, 18, false, "As if the High Class Archfiend Helmet had doubled it.")) {
			screen.playOnScreen(Calculator.test(item).withQuantity(2), null);
			return at - y;
		}

		if (ui.button("Deleted", x + half + 4, at, half, 18, false, "As if the High Class Archfiend Helmet had deleted it. Turn it on for real drops on the General page.")) {
			screen.playOnScreen(Calculator.test(item).asDeleted(), null);
			return at - y;
		}

		at += 26;
		TestRun run = AnimationQueue.INSTANCE.tests;

		if (run.running() && run.size() > 1) {
			ui.text("Previewing " + run.position() + " of " + run.size(), x + 2, at + 4, Theme.ACCENT);

			if (ui.button(run.paused() ? "Resume" : "Pause", x + bw + 4, at, bw, 17)) {
				if (run.paused()) {
					run.resume();
				} else {
					run.pause();
				}
			}

			if (ui.button("Stop", x + 2 * (bw + 4), at, bw, 17)) {
				run.stop();
			}

			at += 24;
		}

		ui.text("Preview a whole list", x + 2, at, Theme.ACCENT);
		at += 13;
		List<String> groups = RngsCommands.GROUPS;

		for (int i = 0; i < groups.size(); i++) {
			String group = groups.get(i);
			int gx = x + i % 3 * (bw + 4);
			int gy = at + i / 3 * 20;

			if (ui.visible(gy, 17) && ui.button(group.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + group.substring(1), gx, gy, bw, 17, false, "")) {
				screen.playList(RngsCommands.group(group).stream().map(Calculator::test).toList());
				return at - y;
			}
		}

		at += (groups.size() + 2) / 3 * 20 + 6;
		ui.card(x, at, w, 2 * OptionRow.HEIGHT + 4);
		screen.row(Settings.TEST_GAP, x + 2, at + 2, w - 4);
		screen.row(Settings.MUTE_TESTS, x + 2, at + 2 + OptionRow.HEIGHT, w - 4);
		return at + 50 - y;
	}
}
