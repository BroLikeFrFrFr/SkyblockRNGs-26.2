package com.brolikefrfr.skyblockrngs.client.accessories;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.SkyblockRNGsClient;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.SkyBlock;
import com.brolikefrfr.skyblockrngs.client.gui.MpScreen;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.Tier;
import com.brolikefrfr.skyblockrngs.client.util.JsonFiles;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * Remembers what is in the accessory bag. Only the pages that the player opens are read. Nothing is clicked and nothing is
 * asked from the server, so a page that the player did not look at stays unknown.
 */
public final class AccessoryBag {
	public static final AccessoryBag INSTANCE = new AccessoryBag();
	private static final Pattern TITLE = Pattern.compile("(?:\\((?<page>\\d+)/(?<pages>\\d+)\\)\\s*)?Accessory Bag(?:\\s*\\(?(?:Page )?(?<page2>\\d+)/(?<pages2>\\d+)\\)?)?", Pattern.CASE_INSENSITIVE);
	/** On the arrows, for a title that does not say the page. */
	private static final Pattern ARROW = Pattern.compile("Page (?<page>\\d+)");
	/** "a MYTHIC DUNGEON ACCESSORY a" on recombobulated ones. */
	private static final Pattern RARITY = Pattern.compile("\\b(VERY SPECIAL|SPECIAL|COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SUPREME|ULTIMATE)\\b.*\\b(?:ACCESSORY|HATCESSORY)\\b");
	private static final Pattern PROFILE = Pattern.compile("(?:You are playing on profile|Your profile was changed to): (?<name>\\w+).*");
	/** Turning a page closes the menu for a moment. */
	private static final int CLOSED = 5;
	/** The open page is also read without a sign of a change, this often. */
	private static final int AGAIN = 4;

	/** @param tier the rarity it has now, so after a Recombobulator */
	public record Owned(String id, String name, Tier tier, boolean recombobulated) {
		public String line() {
			return Accessory.line(id);
		}

		public int place() {
			Accessory known = Accessory.byId(id);
			return known == null ? 0 : known.place();
		}

		public int power() {
			return Accessory.power(id, tier);
		}
	}

	/**
	 * What one page showed when it was last open.
	 *
	 * @param missing lines of accessories that have a slot there, but are not in the bag
	 * @param order   a higher number was read later
	 * @param came    IDs that were not on this page the time before
	 * @param gone    lines that were on this page the time before
	 */
	private record Page(List<Owned> owned, Set<String> missing, long order, Set<String> came, Set<String> gone) {
		boolean has(String line) {
			return missing.contains(line) || owned.stream().anyMatch(o -> o.line().equals(line));
		}

		Set<String> lines() {
			Set<String> lines = new TreeSet<>(missing);
			owned.forEach(o -> lines.add(o.line()));
			return lines;
		}

		Set<String> ids() {
			return owned.stream().map(Owned::id).collect(Collectors.toCollection(TreeSet::new));
		}
	}

	private static final class Profile {
		final Map<Integer, Page> pages = new TreeMap<>();
		int count;
		long order;
		long seen;
		/** What the menu was last shown for, or 0 when it never was. */
		int shown;

		/**
		 * Whether a page shows something else by now. That is so when a page that was read later got an accessory from it, or
		 * lost one that is nowhere to be seen.
		 */
		boolean old(Page page) {
			return pages.values().stream().filter(p -> p.order > page.order).anyMatch(p -> !Collections.disjoint(p.came, page.ids())
					|| p.gone.stream().anyMatch(line -> pages.values().stream().noneMatch(any -> any.has(line))));
		}
	}

	private final Map<String, Profile> profiles = new TreeMap<>();
	private String profile = "";
	/** Pages opened since the bag was opened. */
	private final Set<Integer> visit = new HashSet<>();
	private boolean waiting;
	private boolean changed;
	private int ticks;
	private int version;
	private int page;
	private Screen last;
	private int closed;

	private static Path file() {
		return Config.get().folder.resolve("accessories.json");
	}

	private Profile current() {
		return profiles.computeIfAbsent(profile, p -> new Profile());
	}

	/** The server changed something in the open menu. */
	public void markChanged() {
		changed = true;
	}

	/** Every profile has its own bag. */
	public synchronized void chat(String message) {
		Matcher matcher = PROFILE.matcher(message);

		if (matcher.matches() && !matcher.group("name").equals(profile)) {
			// Read before the first message about a profile.
			if (profile.isEmpty() && profiles.containsKey("")) {
				profiles.putIfAbsent(matcher.group("name"), profiles.remove(""));
			}

			profile = matcher.group("name");
			visit.clear();
			version++;
			save();
		}
	}

	public void tick(Minecraft client) {
		Screen screen = client.gui.screen();
		closed = screen == null ? closed + 1 : 0;

		if (closed == CLOSED) {
			close();
		}

		if (screen != last) {
			last = screen;
			changed = true;
		}

		if (!changed && ++ticks < AGAIN) {
			return;
		}

		changed = false;
		ticks = 0;
		page = 0;

		if (isBag(screen)) {
			Matcher title = title(screen);

			try {
				read(((ContainerScreen) screen).getMenu(), number(title, "page"), number(title, "pages"));
			} catch (RuntimeException e) {
				SkyblockRNGs.LOGGER.error("Could not read the accessory bag", e);
			}
		}
	}

	private static Matcher title(Screen screen) {
		Matcher title = TITLE.matcher(plain(screen.getTitle()));
		return title.matches() ? title : null;
	}

	/** Whether this is the accessory bag, and the mod may read it. */
	public static boolean isBag(Screen screen) {
		Values settings = Config.get().settings;
		return screen instanceof ContainerScreen && settings.on(Settings.ENABLED) && (!settings.on(Settings.ONLY_SKYBLOCK) || SkyBlock.active()) && title(screen) != null;
	}

	private static int number(Matcher title, String group) {
		String text = title.group(group) == null ? title.group(group + "2") : title.group(group);
		return text == null ? 0 : Integer.parseInt(text);
	}

	/** @param number the page, or 0 when the title does not say it */
	private void read(ChestMenu menu, int number, int pages) {
		List<Owned> owned = new ArrayList<>();
		Set<String> missing = new HashSet<>();
		boolean filled = false;
		int before = 0;
		int after = 0;

		for (int slot = 0; slot < menu.getRowCount() * 9; slot++) {
			ItemStack stack = menu.getSlot(slot).getItem();
			filled |= !stack.isEmpty();
			String id = stack.isEmpty() ? null : ItemStacks.skyblockId(stack);

			if (id != null) {
				Accessory known = Accessory.byId(id);
				boolean raised = ItemStacks.recombobulated(stack);
				Tier tier = rarity(stack);

				// An accessory of the list counts, whatever its description looks like.
				if (tier == null && known != null) {
					tier = raised ? Accessory.raised(known.tier()) : known.tier();
				}

				if (tier != null) {
					owned.add(new Owned(id, known == null ? plain(stack.getHoverName()) : known.name(), tier, raised));
				}
			} else if (!stack.isEmpty()) {
				String name = plain(stack.getHoverName());
				Accessory known = Accessory.byName(name);

				if (known != null) {
					missing.add(known.line());
				} else if (BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals("gray_dye")) {
					missing.add(name);
				} else if (name.equals("Next Page")) {
					after = arrow(stack);
				} else if (name.equals("Previous Page")) {
					before = arrow(stack);
				}
			}
		}

		// The menu opens before the server sends what is in it.
		if (filled) {
			page = number > 0 ? number : after > 1 ? after - 1 : before > 0 ? before + 1 : 1;
			visit.add(page);
			update(page, pages > 0 ? pages : -Math.max(page, after), owned, missing, System.currentTimeMillis());
		}
	}

	private static int arrow(ItemStack stack) {
		for (Component line : stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines()) {
			Matcher matcher = ARROW.matcher(plain(line));

			if (matcher.find()) {
				return Integer.parseInt(matcher.group("page"));
			}
		}

		return 0;
	}

	private static String plain(Component text) {
		return text.getString().replaceAll("\u00A7.", "").strip();
	}

	private static Tier rarity(ItemStack stack) {
		Tier tier = null;

		for (Component line : stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines()) {
			Tier found = rarity(plain(line));
			tier = found == null ? tier : found;
		}

		return tier;
	}

	static Tier rarity(String line) {
		Matcher matcher = RARITY.matcher(line);
		return !matcher.find() ? null : matcher.group(1).equals("SUPREME") ? Tier.DIVINE : Tier.valueOf(matcher.group(1).replace(' ', '_'));
	}

	/**
	 * Replaces what is known about one page. Does not use Minecraft, so that it can be tested.
	 *
	 * @param pages how many the bag has, or negative when it has at least that many
	 */
	synchronized void update(int number, int pages, List<Owned> owned, Set<String> missing, long now) {
		Profile p = current();

		if (pages < 0) {
			p.count = Math.max(p.count, -pages);
		} else if (p.count != pages) {
			p.pages.clear();
			p.count = pages;
		}

		Page before = p.pages.get(number);

		if (before != null && before.owned.equals(owned) && before.missing.equals(missing) && !p.old(before)) {
			// Nothing is new. The time is only saved with the next change.
			p.seen = now;
			return;
		}

		// Changes count until every page was looked at. A page can also arrive in parts, then they cancel each other out.
		boolean done = complete();
		Page next = new Page(List.copyOf(owned), Set.copyOf(missing), ++p.order, new TreeSet<>(), new TreeSet<>());

		if (before != null) {
			next.came.addAll(next.ids());
			next.came.removeAll(before.ids());
			next.gone.addAll(before.lines());

			if (!done) {
				next.came.addAll(before.came);
				next.came.retainAll(next.ids());
				next.gone.addAll(before.gone);
			}

			next.gone.removeAll(next.lines());
		}

		p.pages.put(number, next);
		p.seen = now;
		version++;
		save();
	}
	/** The bag was closed. The menu opens again when there is something new to tell. */
	private synchronized void close() {
		Profile p = current();
		boolean all = p.count > 0 && visit.size() >= p.count && complete();
		visit.clear();

		if (all && Config.get().settings.str(Settings.MP_SIDE).equals("Off") && (waiting || p.shown != 0 && p.shown != fingerprint(p))) {
			SkyblockRNGsClient.openNextTick(() -> new MpScreen(null));
		}
	}

	private static int fingerprint(Profile p) {
		int hash = p.pages.values().stream().flatMap(page -> page.owned.stream()).mapToInt(o -> o.id().hashCode() * 31 + o.tier().ordinal()).sum();
		return hash == 0 ? 1 : hash;
	}

	/** Called while the menu is open. */
	public synchronized void shown() {
		Profile p = current();
		waiting = !complete();
		int now = fingerprint(p);

		if (!waiting && p.shown != now) {
			p.shown = now;
			save();
		}
	}

	/** Whether every page was opened, so that nothing is missing. */
	public synchronized boolean complete() {
		return count() > 0 && toOpen().isEmpty();
	}

	/** How many pages the bag has, or 0 when it was never opened. */
	public synchronized int count() {
		return current().count;
	}

	public synchronized List<Integer> toOpen() {
		Profile p = current();
		List<Integer> pages = new ArrayList<>();

		for (int page = 1; page <= p.count; page++) {
			if (!p.pages.containsKey(page) || p.old(p.pages.get(page))) {
				pages.add(page);
			}
		}

		return pages;
	}

	/** Everything in the bag, as far as it is known. What moved to another page counts only once. */
	public synchronized List<Owned> owned() {
		Profile p = current();
		Map<String, Owned> owned = new LinkedHashMap<>();
		p.pages.values().stream().sorted(Comparator.comparingLong(Page::order).reversed()).forEach(page -> {
			boolean old = p.old(page);
			page.owned.stream().filter(o -> !old || p.pages.values().stream().noneMatch(q -> q.order > page.order && q.has(o.line()))).forEach(o -> owned.putIfAbsent(o.id(), o));
		});
		return List.copyOf(owned.values());
	}

	/** Whether it is sure what the player has of a line. */
	public synchronized boolean knows(String line) {
		return complete() || current().pages.values().stream().anyMatch(page -> page.has(line));
	}

	/** Changes whenever something about the bag changes. */
	public synchronized int version() {
		return version;
	}

	/** The page that is open, or 0. */
	public int page() {
		return page;
	}
	/** When a page was last read, in milliseconds since 1970. */
	public synchronized long seen() {
		return current().seen;
	}

	public synchronized void load() {
		profiles.clear();
		visit.clear();
		waiting = false;
		profile = "";
		version++;
		JsonObject json = JsonFiles.read(file());

		if (json == null) {
			JsonFiles.backup(file(), Config.get().folder.resolve("backups"));
			return;
		}

		try {
			if (json.has("profiles") && json.get("version").getAsInt() == 2) {
				json.getAsJsonObject("profiles").entrySet().forEach(e -> profiles.put(e.getKey(), profile(e.getValue().getAsJsonObject())));
				profile = json.get("profile").getAsString();
			}
		} catch (RuntimeException e) {
			SkyblockRNGs.LOGGER.warn("Could not read the saved accessories, so the bag has to be opened again", e);
			profiles.clear();
		}
	}

	private static Profile profile(JsonObject json) {
		Profile p = new Profile();
		p.count = json.get("count").getAsInt();
		p.seen = json.get("seen").getAsLong();
		p.shown = json.get("shown").getAsInt();
		json.getAsJsonObject("pages").entrySet().forEach(e -> {
			JsonObject page = e.getValue().getAsJsonObject();
			List<Owned> owned = new ArrayList<>();
			page.getAsJsonArray("owned").forEach(o -> {
				JsonObject item = o.getAsJsonObject();
				owned.add(new Owned(item.get("id").getAsString(), item.get("name").getAsString(), Tier.valueOf(item.get("tier").getAsString()), item.get("recombobulated").getAsBoolean()));
			});
			Page read = new Page(List.copyOf(owned), names(page, "missing"), page.get("order").getAsLong(), names(page, "came"), names(page, "gone"));
			p.pages.put(Integer.parseInt(e.getKey()), read);
			p.order = Math.max(p.order, read.order);
		});
		return p;
	}

	private static Set<String> names(JsonObject json, String key) {
		Set<String> names = new TreeSet<>();
		json.getAsJsonArray(key).forEach(name -> names.add(name.getAsString()));
		return names;
	}

	private void save() {
		JsonObject all = new JsonObject();
		profiles.forEach((name, p) -> {
			JsonObject pages = new JsonObject();
			p.pages.forEach((number, page) -> {
				JsonObject json = new JsonObject();
				JsonArray owned = new JsonArray();
				page.owned.forEach(o -> owned.add(JsonFiles.GSON.toJsonTree(o)));
				json.add("owned", owned);
				json.addProperty("order", page.order);
				json.add("missing", JsonFiles.GSON.toJsonTree(page.missing));
				json.add("came", JsonFiles.GSON.toJsonTree(page.came));
				json.add("gone", JsonFiles.GSON.toJsonTree(page.gone));
				pages.add("" + number, json);
			});
			JsonObject json = new JsonObject();
			json.addProperty("count", p.count);
			json.addProperty("seen", p.seen);
			json.addProperty("shown", p.shown);
			json.add("pages", pages);
			all.add(name, json);
		});
		JsonObject json = new JsonObject();
		json.addProperty("version", 2);
		json.addProperty("profile", profile);
		json.add("profiles", all);
		Path target = file();
		History.WRITER.execute(() -> JsonFiles.write(target, json));
	}
}
