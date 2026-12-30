package com.brolikefrfr.skyblockrngs.client.gui;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.brolikefrfr.skyblockrngs.client.accessories.Accessory;
import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Kind;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Part;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Upgrade;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Way;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.minecraft.client.gui.screens.Screen;

/**
 * The big menu of /srng mp: what to do next on the left, and every price of the one under the mouse on the right. A click opens
 * the Auction House, a right click the Bazaar and a middle click the recipe.
 */
public final class MpScreen extends UiScreen {
	private static final int ROW = 36;
	private static final String SOULBOUND = "Soulbound";
	private static final List<String> TABS = List.of("All", "Buy", "Craft", "Upgrade", "Recomb", SOULBOUND);

	private final MpList list = new MpList();
	private String tab = TABS.getFirst();
	/** The ID of the chosen accessory. Empty for the best one, also after that one changes. */
	private String chosen = "";
	/** The mouse has to move before it chooses something, so that the best one shows first. */
	private int startX = -1;
	private int startY;
	private boolean moved;

	public MpScreen(Screen parent) {
		super("Magical Power", parent);
	}

	/** The list from the best to the worst, for automated tests. */
	public List<Upgrade> upgrades() {
		return list.upgrades;
	}

	/** Every soulbound one that is still needed, for automated tests. */
	public List<Upgrade> soulbound() {
		return list.soulbound;
	}

	@Override
	protected void draw(int screenW, int screenH) {
		AccessoryBag bag = AccessoryBag.INSTANCE;
		bag.shown();
		startY = startX < 0 ? ui.mouseY : startY;
		startX = startX < 0 ? ui.mouseX : startX;
		moved |= ui.mouseX != startX || ui.mouseY != startY;
		list.refresh();
		boolean empty = list.upgrades.isEmpty();
		int w = Math.min(empty ? 330 : 780, screenW - 16);
		int h = Math.min(empty ? 96 : 480, screenH - 16);
		int x = (screenW - w) / 2;
		int y = (screenH - h) / 2;
		Shapes.window(ui.g, x, y, w, h, 9, Theme.BACKGROUND, Theme.BORDER);
		ui.big(title.getString(), x + 14, y + 11, 1.6f, Theme.TEXT);

		if (ui.icon("\u2715", "Close", x + w - 26, y + 9, 16, Theme.MUTED)) {
			onClose();
		}

		if (bag.count() > 0) {
			int left = MpList.pages(ui, x + w - 32, y + 10);
			ui.text("Pages", left - 34, y + 13, Theme.MUTED);
		}

		if (empty) {
			ui.paragraph(bag.count() == 0 ? "Open your accessory bag and turn through its pages. Your next best MP shows up right away."
					: bag.complete() ? "There is nothing left to get." : MpList.left(), x + 14, y + 40, w - 28, Theme.TEXT);
			return;
		}

		int after = x + 24 + ui.font.width(title.getString()) * 8 / 5;
		String now = "You have " + MpList.mp(list.power) + (bag.complete() ? "" : " so far");
		ui.text(now, after, y + 16, Theme.ACCENT);
		ui.tip(after, y + 12, ui.font.width(now), 14, "From the rarities in your accessory bag. MP from Abiphone contacts is not in it.");

		int top = y + 36;
		int bottom = y + h - 21;
		int listW = (w - 30) * 54 / 100;
		list(x + 10, top, listW, bottom);
		details(selected(), x + 20 + listW, top, w - 30 - listW, bottom - top);
		String hint = bag.complete() ? "Turn the pages of your accessory bag to update this. Last look: " + ago(System.currentTimeMillis() - bag.seen()) : MpList.left();
		ui.text(hint, x + 12, y + h - 14, w - 24, bag.complete() ? Theme.FAINT : Theme.WARNING);
	}

	private Upgrade selected() {
		List<Upgrade> rows = rows();
		return Stream.concat(rows.stream(), list.upgrades.stream()).filter(u -> id(u).equals(chosen)).findFirst().orElse(rows.isEmpty() ? list.upgrades.getFirst() : rows.getFirst());
	}

	private static String id(Upgrade u) {
		return u.best().id();
	}

	/** What the open tab lists. */
	private List<Upgrade> rows() {
		return tab.equals(SOULBOUND) ? list.soulbound : tab.equals("All") ? list.upgrades : list.upgrades.stream().filter(u -> u.best().kind().title.equals(tab)).toList();
	}

	private void list(int x, int y, int w, int bottom) {
		int space = (w - (TABS.size() - 1) * 3 - TABS.stream().mapToInt(ui.font::width).sum()) / TABS.size();
		int tabX = x;

		for (int i = 0; i < TABS.size(); i++) {
			String name = TABS.get(i);
			int tabW = ui.font.width(name) + space;

			if (ui.button(name, tabX, y, tabW, 16, name.equals(tab), i == 0 ? "" : tip(name))) {
				tab = name;
				chosen = "";
			}

			tabX += tabW + 3;
		}

		List<Upgrade> rows = rows();
		Upgrade selected = selected();
		int top = y + 21;
		int offset = ui.scrollArea("mp " + tab, x, top, w, bottom - top, rows.size() * ROW);
		ui.clip(x, top, w, bottom - top);

		for (int i = 0; i < rows.size(); i++) {
			int cy = top - offset + i * ROW;

			if (ui.visible(cy, ROW)) {
				row(rows.get(i), rows.get(i) == selected, i + 1, x, cy, w - 8);
			}
		}

		ui.unclip();

		if (rows.isEmpty()) {
			ui.text(tab.equals(SOULBOUND) ? "You have every soulbound one that gives more MP." : "Nothing here.", x + 4, top + 6, Theme.MUTED);
		}
	}

	private static String tip(String tab) {
		return switch (tab) {
			case "Buy" -> "Where buying it is the cheapest.";
			case "Craft" -> "Where crafting it is the cheapest.";
			case "Upgrade" -> "Where turning the one you have into a better one is the cheapest.";
			case "Recomb" -> "Where a Recombobulator 3000 is the cheapest.";
			default -> "Every soulbound accessory that you still need. You have to get these yourself.";
		};
	}

	private void row(Upgrade u, boolean on, int number, int x, int y, int w) {
		Way best = u.best();
		boolean over = ui.hover(x, y, w, ROW - 3);
		Shapes.roundRect(ui.g, x, y, w, ROW - 3, 5, on ? Theme.SELECTED : over ? Theme.HOVER : Theme.PANEL);

		if (on) {
			Shapes.roundRect(ui.g, x, y + 5, 2, ROW - 13, 1, Theme.ACCENT);
		}

		ui.centered("" + number, x + 3, y + 13, 22, number == 1 ? Theme.ACCENT : Theme.FAINT);
		ui.item(MpList.picture(best), x + 28, y + 5, 1.4f);
		String gain = "+" + best.gain() + " MP";
		String each = MpList.each(best);
		ui.text(gain, x + w - 8 - ui.font.width(gain), y + 6, Theme.ACCENT);
		ui.text(each, x + w - 8 - ui.font.width(each), y + 19, Theme.MUTED);
		ui.text(best.name(), x + 58, y + 6, w - 74 - ui.font.width(gain), MpList.color(best));
		int tag = MpList.tag(ui, best, x + 58, y + 17);
		ui.text(best.coins() == null ? best.how() : MpList.coins(best) + " coins", x + 63 + tag, y + 19, w - 79 - tag - ui.font.width(each), Theme.TEXT);
		ui.mark("row " + number, x, y, w, ROW - 3);

		if (over && moved) {
			chosen = id(u);
		}

		// The other menu comes from the server, so this one has to make room.
		if (MpList.click(ui, best, x, y, w, ROW - 3)) {
			minecraft.gui.setScreen(null);
		}
	}

	private void details(Upgrade u, int x, int y, int w, int h) {
		Way best = u.best();
		boolean soulbound = tab.equals(SOULBOUND);
		int number = soulbound ? 0 : list.upgrades.indexOf(u) + 1;
		Shapes.roundRect(ui.g, x, y, w, h, 6, Theme.PANEL);
		List<String> clicks = MpList.clicks(best);
		h -= 9 + clicks.size() * 11;

		for (int i = 0; i < clicks.size(); i++) {
			ui.text(clicks.get(i), x + 12, y + h + 5 + i * 11, w - 24, Theme.ACCENT);
		}

		int offset = ui.scrollArea("mp details " + id(u), x, y + 3, w - 2, h - 6, height(u, w));
		ui.clip(x, y, w, h);
		int at = y - offset + 10;
		ui.text(soulbound ? "STILL NEEDED" : number == 1 ? "NEXT BEST" : "NUMBER " + number, x + 12, at, number == 1 ? Theme.ACCENT : Theme.FAINT);
		at += 13;
		ui.item(MpList.picture(best), x + 12, at, 2.75f);
		int left = x + 66;
		float size = Math.min(1.4f, (w - 76) / (float) ui.font.width(best.name()));
		ui.big(best.name(), left, at + 2, size, MpList.color(best));
		String rarity = best.before() == null ? "" : best.before().title().toUpperCase(Locale.ROOT) + " \u2192 ";
		ui.text(rarity, left, at + 17, best.before() == null ? 0 : MpList.color(best));
		ui.text(best.tier().title().toUpperCase(Locale.ROOT), left + ui.font.width(rarity), at + 17, ChecklistScreen.nameColor(best.tier().color));
		ui.big("+" + best.gain() + " MP", left, at + 29, 1.4f, Theme.ACCENT);
		at += 52;

		Way buy = u.way(Kind.BUY);
		Way craft = u.way(Kind.UPGRADE) == null ? u.way(Kind.CRAFT) : u.way(Kind.UPGRADE);
		Way raise = u.way(Kind.RECOMBOBULATE);
		Way get = u.way(Kind.OTHER);
		boolean target = buy != null || craft != null || get != null;

		if (target) {
			at += price("Buy price", buy, buy == best, best.soulbound() ? "Soulbound" : MpList.priced() ? "Not for sale" : "No price", x + 10, at, w - 24);
			at += price(craft != null && craft.kind() == Kind.UPGRADE ? "Upgrade price" : "Craft price", craft, craft == best, noRecipe(best), x + 10, at, w - 24);
		}

		if (u.current() != null && (raise != null || !soulbound)) {
			at += price("Recomb price", raise, raise == best, u.current().recombobulated() ? "Yours is recombobulated already" : "Not possible", x + 10, at, w - 24);
		}

		at += 4;
		at += ui.paragraph(MpList.verdict(u), x + 12, at, w - 26, best.coins() == null ? Theme.WARNING : Theme.SUCCESS) + 5;

		if (u.current() != null && best.kind() != Kind.RECOMBOBULATE) {
			at += ui.paragraph("You have the " + u.current().name() + ".", x + 12, at, w - 26, Theme.MUTED) + 5;
		} else if (u.extra()) {
			at += ui.paragraph("Needs a free slot in your bag.", x + 12, at, w - 26, Theme.MUTED) + 5;
		}

		Way recipe = craft != null ? craft : get != null ? get : best == buy ? buy : null;

		if (recipe != null) {
			ui.text(craft == null ? recipe == buy ? "Where to buy it" : "How to get it" : craft.kind() == Kind.UPGRADE ? "To upgrade it" : "To craft it", x + 12, at + 2, Theme.TEXT);
			at += 14;
			at += ui.paragraph(recipe.how() + ".", x + 12, at, w - 26, Theme.MUTED) + 3;

			for (Part part : recipe.parts()) {
				String cost = part.have() ? "you have it" : Prices.format(part.coins(), false);
				ui.text((part.name().equals("Coins") ? "" : String.format(Locale.ROOT, "%,dx ", part.amount())) + part.name(), x + 12, at, w - 34 - ui.font.width(cost), Theme.TEXT);
				ui.text(cost, x + w - 14 - ui.font.width(cost), at, part.have() ? Theme.SUCCESS : Theme.MUTED);
				at += 11;
			}
		}

		ui.unclip();
		ui.mark("details", x, y, w, h);
	}

	private static String noRecipe(Way way) {
		Accessory accessory = Accessory.byId(way.id());
		return accessory == null || accessory.cost().isEmpty() || Upgrades.shop(accessory) ? "Cannot be crafted" : "A part has no price";
	}

	/** One line with a price. The best one stands out. */
	private int price(String label, Way way, boolean best, String without, int x, int y, int w) {
		Shapes.roundRect(ui.g, x, y, w, 25, 4, best && way.coins() != null ? 0x3074E6A0 : Theme.CONTROL);
		ui.text(label, x + 7, y + 4, way == null ? Theme.FAINT : Theme.TEXT);

		if (way == null) {
			ui.text(without, x + 7, y + 14, w - 14, Theme.FAINT);
			return 28;
		}

		if (best && way.coins() != null) {
			int tag = x + 12 + ui.font.width(label);
			Shapes.roundRect(ui.g, tag, y + 2, ui.font.width("BEST") + 8, 12, 3, Theme.SUCCESS);
			ui.text("BEST", tag + 4, y + 4, 0xFF17171D);
		}

		String coins = MpList.coins(way) + (way.coins() == null ? "" : " coins");
		String each = MpList.each(way);
		ui.text("+" + way.gain() + " MP, " + way.tier().title(), x + 7, y + 14, w - 20 - ui.font.width(each), Theme.MUTED);
		ui.text(coins, x + w - 7 - ui.font.width(coins), y + 4, best ? Theme.SUCCESS : Theme.TEXT);
		ui.text(each, x + w - 7 - ui.font.width(each), y + 14, Theme.MUTED);
		return 28;
	}

	/** How much room the details need, a little more than they use. */
	private int height(Upgrade u, int w) {
		Way recipe = u.way(Kind.UPGRADE) != null ? u.way(Kind.UPGRADE) : u.way(Kind.CRAFT) != null ? u.way(Kind.CRAFT) : u.way(Kind.OTHER) != null ? u.way(Kind.OTHER) : u.way(Kind.BUY);
		boolean target = u.way(Kind.BUY) != null || recipe != null;
		int prices = (target ? 2 : 0) + (u.current() == null ? 0 : 1);
		return 79 + prices * 28 + ui.height(MpList.verdict(u), w - 26) + 5 + 25 + (recipe == null ? 0 : 17 + ui.height(recipe.how() + ".", w - 26) + recipe.parts().size() * 11);
	}

	private static String ago(long millis) {
		long minutes = Math.max(0, millis / 60_000);
		return minutes < 1 ? "just now" : minutes < 60 ? minutes + "m ago" : minutes < 1440 ? minutes / 60 + "h ago" : minutes / 1440 + "d ago";
	}
}