package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.brolikefrfr.skyblockrngs.client.accessories.Accessory;
import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Kind;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Upgrade;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Way;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.detection.SkyBlock;
import com.brolikefrfr.skyblockrngs.client.gui.components.Ui;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** The list of what to do next for Magical Power, and the parts that the big menu and the one next to the bag share. */
final class MpList {
	private static final Map<String, ItemStack> PICTURES = new HashMap<>();
	List<Upgrade> upgrades = List.of();
	List<Upgrade> soulbound = List.of();
	int power;
	/** A double click is one click. */
	private static final int AGAIN = 500;
	private static long sent;
	private int version = -1;
	private long next;

	/** Works it out again as soon as the bag changes, and every second because prices can arrive. */
	void refresh() {
		AccessoryBag bag = AccessoryBag.INSTANCE;
		int now = bag.version();

		if (now != version || Util.getMillis() >= next) {
			version = now;
			next = Util.getMillis() + 1000;
			boolean all = bag.complete();
			var owned = bag.owned();
			upgrades = Upgrades.find(owned, Prices.INSTANCE::price, line -> all || bag.knows(line));
			soulbound = Upgrades.soulbound(owned, Prices.INSTANCE::price, line -> all || bag.knows(line));
			power = Upgrades.power(owned);
		}
	}

	/** Whether the commands exist here. */
	static boolean commands() {
		return Minecraft.getInstance().getConnection() != null && (!Config.get().settings.on(Settings.ONLY_SKYBLOCK) || SkyBlock.active());
	}

	/** Sends one command for one click of the player, as if they had typed it. Nothing else ever calls this. */
	static boolean send(String command) {
		if (command.isEmpty() || !commands() || Util.getMillis() - sent < AGAIN) {
			return false;
		}

		sent = Util.getMillis();
		Minecraft.getInstance().getConnection().sendCommand(command);
		return true;
	}

	/** Left click: Auction House, right click: Bazaar, middle click: recipe. @return whether a command was sent */
	static boolean click(Ui ui, Way way, int x, int y, int w, int h) {
		String command = ui.clicked(x, y, w, h) ? way.auction() : ui.rightClicked(x, y, w, h) ? way.bazaar(Prices.INSTANCE::onBazaar) : ui.middleClicked(x, y, w, h) ? way.recipe() : "";
		return send(command);
	}

	/** What the clicks do, one line for each. */
	static List<String> clicks(Way way) {
		if (!commands()) {
			return List.of("Join SkyBlock to open things from here");
		}

		List<String> lines = new ArrayList<>();
		String bazaar = way.bazaar(Prices.INSTANCE::onBazaar);

		if (!way.auction().isEmpty()) {
			lines.add("Left click: Auction House");
		}

		if (!bazaar.isEmpty()) {
			lines.add("Right click: " + bazaar.substring(3) + " on the Bazaar");
		}

		if (!way.recipe().isEmpty()) {
			lines.add("Middle click: recipe");
		}

		return lines.isEmpty() ? List.of("Soulbound, so there is nothing to open") : lines;
	}

	/** From the drop list or from the pictures of all other items. */
	static ItemStack picture(Way way) {
		return PICTURES.computeIfAbsent(way.name(), n -> {
			Accessory accessory = Accessory.byName(n);
			RngItem listed = accessory == null ? null : Registry.bySkyblockId(accessory.id());
			return listed != null ? ItemStacks.of(listed) : ItemStacks.named(n);
		});
	}

	/** The colour of the rarity, for the name. */
	static int color(Way way) {
		return ChecklistScreen.nameColor((way.before() == null ? way.tier() : way.before()).color);
	}

	static int color(Kind kind) {
		return switch (kind) {
			case BUY -> 0xFFF2C14E;
			case CRAFT -> 0xFF74E6A0;
			case UPGRADE -> 0xFF72B7F5;
			case RECOMBOBULATE -> 0xFFF08BE0;
			case OTHER -> 0xFFB0B0BC;
		};
	}

	/** What to do, in one word. */
	static String title(Way way) {
		return way.kind() == Kind.OTHER && way.soulbound() ? "Soulbound" : way.kind().title;
	}

	/** A small coloured label that says what to do. @return its width */
	static int tag(Ui ui, Way way, int x, int y) {
		Kind kind = way.kind();
		String title = title(way);
		int w = ui.font.width(title) + 8;
		Shapes.roundRect(ui.g, x, y, w, 12, 3, color(kind) & 0xFFFFFF | 0x38000000);
		ui.text(title, x + 4, y + 2, color(kind));
		return w;
	}

	/** One small box for each page of the bag: green when it was read. @return where they start */
	static int pages(Ui ui, int right, int y) {
		AccessoryBag bag = AccessoryBag.INSTANCE;
		List<Integer> open = bag.toOpen();
		int x = right - bag.count() * 17;

		for (int page = 1; page <= bag.count(); page++) {
			int cx = x + (page - 1) * 17;
			boolean done = !open.contains(page);
			Shapes.roundRect(ui.g, cx, y, 15, 13, 3, done ? 0x3874E6A0 : 0x38FFC66D);
			ui.centered("" + page, cx, y + 3, 15, done ? Theme.SUCCESS : Theme.WARNING);

			if (page == bag.page()) {
				ui.g.fill(cx + 3, y + 14, cx + 12, y + 15, done ? Theme.SUCCESS : Theme.WARNING);
			}

			ui.tip(cx, y, 15, 13, done ? "Page " + page + " was read." : "Page " + page + " was not read yet. Turn to it in your accessory bag.");
			ui.mark((done ? "seen " : "open ") + page, cx, y, 15, 13);
		}

		return x;
	}

	/** Which pages are left, or an empty text. */
	static String left() {
		List<Integer> open = AccessoryBag.INSTANCE.toOpen();
		String pages = String.join(", ", open.stream().map(String::valueOf).toList());
		return open.isEmpty() ? "" : open.size() == 1 ? "Turn to page " + pages + " too, then nothing is missing." : "Turn to pages " + pages + " too, then nothing is missing.";
	}

	/** Without prices, nothing can be said about what is better. */
	static boolean priced() {
		return Prices.INSTANCE.price(Upgrades.RECOMBOBULATOR) != null;
	}

	static String verdict(Upgrade upgrade) {
		return !priced() ? "Prices are off or did not load yet." : upgrade.verdict();
	}

	static String coins(Way way) {
		return way.coins() == null ? "No price" : Prices.format(way.coins(), false);
	}

	static String each(Way way) {
		return way.coins() == null ? "" : Prices.format(way.each(), false) + " per MP";
	}

	static String mp(int power) {
		return String.format(Locale.ROOT, "%,d MP", power);
	}

	/** All prices in one text. */
	static String tip(Upgrade upgrade) {
		StringBuilder text = new StringBuilder();

		for (Way way : upgrade.ways()) {
			text.append(title(way)).append(": ").append(way.coins() == null ? way.how() : coins(way) + " for +" + way.gain() + " MP").append(". ");
		}

		return text + verdict(upgrade) + (upgrade.extra() ? " Needs a free slot in your bag." : "") + " " + String.join(". ", clicks(upgrade.best())) + ".";
	}
}