package com.brolikefrfr.skyblockrngs.client.config;

import java.util.List;

import com.brolikefrfr.skyblockrngs.client.gui.Theme;
import com.brolikefrfr.skyblockrngs.client.registry.Category;

/** Settings of the mod itself: detection, filters, queue, prices and the interface. */
public final class Settings {
	public static final OptionSet SET = new OptionSet();

	public static final Option ENABLED = general("Mod").toggle("general.enabled", "Enable SkyblockRNGs", true, "Turns every reveal and all detection on or off.");
	public static final Option ONLY_SKYBLOCK = SET.toggle("general.only_skyblock", "Only in SkyBlock", true,
			"Ignore messages on other servers and in other Hypixel games. Test commands work everywhere.");
	public static final Option SPEED = SET.num("general.speed", "Animation speed", 1, 0.25, 3, 0.05, "Speed of every reveal.");

	public static final Option QUICK = SET.toggle("quick.enabled", "Shorter for smaller drops", true, "Cheaper drops play faster. Timings you change yourself are kept.");
	public static final Option QUICK_LENGTH = SET.num("quick.length", "Their length (ms)", 2500, 500, 10000, 50, "How long the whole reveal of a smaller drop takes.");
	public static final Option QUICK_BELOW = SET.num("quick.below", "Smaller means below", 50_000_000, 0, 1_000_000_000, 1_000_000, "In coins.");

	public static final String HELMET_SECTION = "High Class Archfiend Helmet";
	public static final Option HELMET = general(HELMET_SECTION).toggle("helmet.enabled", "Detect the helmet", true,
			"Sees when you wear the helmet. A drop that it doubles shows how many you got, and one that it deletes is not shown as yours.");
	public static final Option HELMET_DELETED = SET.toggle("helmet.deleted", "Show deleted drops", false,
			"Also plays an animation that says DELETED when the helmet deletes a drop. Deleted drops are never added to your history.");

	public static final Option UI_STYLE = general("Interface").choice("ui.style", "Menu style", Theme.STYLES.getFirst(), Theme.STYLES, "Look of this menu.");
	public static final Option UI_ANIMATIONS = SET.toggle("ui.animations", "Interface animations", true, "Smooth switches and fades in this menu.");
	public static final Option UI_SCALE = SET.choice("ui.scale", "Interface size", "Auto", List.of("Auto", "Small", "Large"), "Size of this menu.");
	public static final Option UI_BLUR = SET.num("ui.blur", "Background blur", 5, 0, 25, 1,
			"How blurry the game looks behind this menu and the fullscreen preview. 0 is no blur. Minecraft's own blur setting is not used here.");
	public static final Option UI_PREVIEW = SET.toggle("ui.preview", "Show live preview", true, "Shows the preview panel on the right.");

	public static final Option QUEUE_DELAY = general("Queue").num("queue.delay", "Gap between drops (ms)", 250, 0, 5000, 50, "Pause between two waiting reveals.");
	public static final Option QUEUE_LENGTH = SET.num("queue.length", "Queue length", 12, 1, 50, 1, "Extra drops are still added to the history.");
	public static final Option QUEUE_GROUP = SET.toggle("queue.group", "Group identical drops", true, "Shows waiting identical drops once, as \"Chimera I x2\".");
	public static final Option TEST_GAP = SET.num("queue.test_gap", "Gap between tests (ms)", 500, 0, 5000, 50, "Pause between previews in commands such as /srng test all.");
	public static final List<String> CHAT_MODES = List.of("Hide all", "Hide animated", "Show all");
	public static final Option CHAT = general("Chat").choice("chat.drops", "Your drop messages", "Hide all", CHAT_MODES,
			"Hides messages such as \"INSANE DROP!\" from your chat. Hide animated: only when the drop plays an animation.");
	public static final Option LOW_PERFORMANCE = general("Performance").toggle("performance.low", "Low-performance mode", false,
			"Fewer particles, no rays and no ambient particles.");
	public static final Option MAX_PARTICLES = SET.num("performance.max_particles", "Particle limit", 200, 0, 420, 10, "Most particles drawn at once.");

	public static final Option COINS = SET.at("Appearance", "Coins after the reveal").toggle("coins.enabled", "Show the coins", true,
			"When the reveal ends, its value is shown on its own in the colour of the name. Needs prices.");
	public static final Option COINS_TIME = SET.num("coins.time", "Time on screen (ms)", 2000, 500, 10000, 100, "How long the coins stay. Shorter when more drops are waiting.");
	public static final Option COINS_SIZE = SET.num("coins.size", "Coins size", 1, 0.4, 2.5, 0.05, "Size of the coins.");
	public static final Option COINS_Y = SET.num("coins.y", "Coins height", 0.18, -0.45, 0.45, 0.01, "0 is the centre of the screen, higher values are lower.");

	public static final Option MASTER_VOLUME = SET.at("Sounds", "Volume").num("sound.master", "Master volume", 1, 0, 1, 0.05, "Multiplies the volume of every reveal sound.");
	public static final Option MUTE_TESTS = SET.toggle("sound.mute_tests", "Silent tests", false, "Test commands and the live preview play no sound.");

	public static final List<String> MODES = List.of("ULTRA RARE ONLY", "RARE RNG DROPS", "ALL SUPPORTED", "CUSTOM");
	public static final Option MODE = SET.at("Filters", "Which drops to show").choice("filter.mode", "Mode", "RARE RNG DROPS", MODES,
			"Ultra: only the most valuable drops. Rare: RNG drops. All: also dyes that are sold in shops. Custom: only the rules below.");
	public static final Option ALWAYS_DYES = SET.toggle("filter.always_dyes", "Always show dyes", true, "RNG dyes ignore the other filters, except the minimum value.");
	public static final Option ALWAYS_FAVOURITES = SET.toggle("filter.always_favourites", "Always show favourites", true, "Favourites ignore the other filters.");
	public static final Option UNLISTED = SET.toggle("filter.unlisted", "Unlisted rare drops", true,
			"Show items that are not in the list when the game calls them CRAZY RARE or better.");
	public static final Option MIN_VALUE = SET.at("Filters", "Rules").num("filter.min_value", "Minimum value", 15_000_000, 0, 1_000_000_000, 1_000_000,
			"Cheaper drops play no animation. In coins, 0 for no limit. Items you turn on yourself and a few wanted ones, such as the Mythological Dye, always play.");
	public static final Option MAX_VALUE = SET.num("filter.max_value", "Maximum value", 0, 0, 10_000_000_000d, 1_000_000, "In coins, 0 for no limit. Needs prices.");
	public static final Option MIN_CLASS = SET.choice("filter.min_class", "Minimum drop title", "Any",
			List.of("Any", "RARE", "VERY RARE", "CRAZY RARE", "INSANE", "PRAY TO RNGESUS"), "Compared with the title in the chat message, when there is one.");
	public static final Option LOOTSHARE = SET.toggle("filter.lootshare", "Loot share drops", true, "Drops you received by helping others.");
	public static final Option METER = SET.toggle("filter.meter", "RNG Meter drops", true, "Drops marked as coming from the RNG Meter.");
	public static final Option CHESTS = SET.toggle("filter.chests", "Dungeon chest rewards", true, "Rewards from chests that you opened.");
	public static final Option PETS = SET.toggle("filter.pets", "Pets", true, "Pet drops.");
	public static final Option BOOKS = SET.toggle("filter.books", "Enchanted books", true, "Enchanted book drops.");
	public static final Option STACKS = SET.toggle("filter.stacks", "Stacked rewards", true, "Rewards of more than one item.");
	public static final List<Option> CATEGORIES;

	static {
		SET.at("Filters", "Categories");
		CATEGORIES = Category.ALL.stream()
				.map(c -> SET.toggle("filter.category." + c.id(), c.name(), true, "Show drops from this category.")).toList();
	}

	public static final Option DETECT_BOOKS = SET.at("Advanced", "Detection").toggle("detect.books", "Identify enchanted books", true,
			"The game only says \"Enchanted Book\". The book that arrives in your inventory shows which one it is.");
	public static final Option CORRELATE = SET.num("detect.window", "Inventory wait (ms)", 1000, 100, 10000, 50, "How long to wait for a book after its message. Everything else plays right away.");
	public static final Option DETECT_INVENTORY = SET.toggle("detect.inventory", "Unannounced pickups", false,
			"Experimental. Shows listed items that enter your inventory without a chat message and without an open menu.");
	public static final Option DETECT_SACKS = SET.toggle("detect.sacks", "Sack messages", false,
			"Experimental. Reads the hover text of sack messages for listed items.");
	public static final Option DEBUG = SET.toggle("detect.debug", "Debug log", false, "Writes detection decisions to the game log. Nothing is sent anywhere.");

	public static final Option PRICES = SET.at("Advanced", "Prices").toggle("price.enabled", "Look up prices", true,
			"Downloads public price lists from api.hypixel.net, lb.tricked.pro and sky.coflnet.com. No player data is sent.");
	public static final Option PRICE_METHOD = SET.choice("price.method", "Price type", "Smart",
			List.of("Smart", "Recent sales", "Lowest BIN", "Bazaar sell offer", "Bazaar instant sell", "Average", "Median"),
			"Smart compares the lowest BIN with what the item really sells for, so overpriced and mistaken listings do not count. Bazaar items use the Bazaar.");
	public static final Option PRICE_FULL = SET.toggle("price.full", "Full numbers", false, "Shows 1,250,000 instead of 1.25M.");
	public static final Option PRICE_UNKNOWN = SET.toggle("price.unknown", "Show unknown prices", false, "Shows \"Unknown\" instead of hiding the price.");
	public static final Option PRICE_REFRESH = SET.num("price.refresh", "Refresh (minutes)", 15, 5, 240, 5, "How long prices are kept.");

	public static final Option HISTORY = SET.at("Advanced", "History").toggle("history.enabled", "Keep drop history", true, "Saved only on this computer. Tests are never counted. The checklist counts your drops either way.");
	public static final Option HISTORY_LIMIT = SET.num("history.limit", "Drops to keep", 100, 10, 100, 10, "The oldest drops are removed first.");
	public static final Option KEYFRAME_EDITOR = SET.at("Advanced", "Tools").toggle("ui.keyframes", "Keyframe editor", false, "Adds the keyframe editor to Animation Studio.");

	public static final String MISC = "Miscellaneous";
	public static final Option COOLDOWN = SET.at(MISC, "Item cooldowns").toggle("misc.cooldown", "Show item cooldowns", true,
			"Sees which item you hold and shows the seconds until its ability is ready again. It only reads the item and what you click, nothing is clicked for you.");
	public static final Option COOLDOWN_READY = SET.toggle("misc.cooldown_ready", "Show when it is ready", true, "Off: the box is only there while something is on cooldown.");
	public static final Option COOLDOWN_KEEP = SET.toggle("misc.cooldown_keep", "Keep after switching items", true, "Cooldowns that still run stay on the screen when you hold something else.");
	public static final Option COOLDOWN_SIZE = SET.num("misc.cooldown_size", "Size", 1, 0.5, 3, 0.05, "Size of the cooldown box.");
	public static final Option COOLDOWN_X = SET.num("misc.cooldown_x", "Horizontal", 0, -0.5, 0.5, 0.01, "0 is the middle of the screen. You can also drag it with /srng guis.");
	public static final Option COOLDOWN_Y = SET.num("misc.cooldown_y", "Vertical", 0.1, -0.5, 0.5, 0.01, "0 is the middle of the screen, higher values are lower.");
	public static final Option RAGNAROCK = SET.at(MISC, "Ragnarock").toggle("misc.ragnarock", "Show the Strength you gained", true,
			"After casting Ragnarock it shows how much Strength you got and how long it lasts.");
	public static final Option RAGNAROCK_SIZE = SET.num("misc.ragnarock_size", "Size", 1, 0.5, 3, 0.05, "Size of the text.");
	public static final Option RAGNAROCK_X = SET.num("misc.ragnarock_x", "Horizontal", 0, -0.5, 0.5, 0.01, "0 is the middle of the screen. You can also drag it with /srng guis.");
	public static final Option RAGNAROCK_Y = SET.num("misc.ragnarock_y", "Vertical", -0.12, -0.5, 0.5, 0.01, "0 is the middle of the screen, higher values are lower.");

	public static final Option MP_SIDE = SET.at(MISC, "Magical Power").choice("misc.mp_side", "Next to the accessory bag", "Left", List.of("Left", "Right", "Off"),
			"Shows your next best MP next to your accessory bag, and updates it with every page you turn to. Off: /srng mp opens after you looked at every page.");

	private Settings() {
	}

	private static OptionSet general(String section) {
		return SET.at("General", section);
	}
}
