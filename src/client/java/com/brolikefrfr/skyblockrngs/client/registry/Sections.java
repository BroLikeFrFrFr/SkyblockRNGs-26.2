package com.brolikefrfr.skyblockrngs.client.registry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The categories and sub categories that an item is listed in. An item can be in several, for example a dye that drops
 * from a slayer boss. It stays one item with one set of settings and stats.
 */
public final class Sections {
	/** For items that fit none of the sub categories. */
	public static final String OTHER = "Other";
	private static final String SPOOKY = "Grim Reaper|Jumpin' Jack|Nightmare|Phantom Fisher|Scarecrow|Werewolf";
	private static final String WINTER = "Frosty|Frozen Steve|Grinch|Nutcracker|Reindrake|\\bYeti";
	private static final String SHARKS = "(?:Blue|Great White|Nurse|Tiger) Shark";
	private static final String BAYOU = "Alligator|Banshee|Bayou Sludge|Dumpster Diver|Titanoboa|Trash Gobbler";
	private static final String LOTUS = "Atoll Croaker|Drowned Captain|Frog Prince|GorF|Lotus Guardian|Puddle Jumper|trophy frog";
	private static final String MARSH = "Bogged|\\bEnt\\b|Nessie|Tadgang|Loch Emperor|Wet Wing";
	private static final String CANYON = "Brineling|Giant Isopod|Haggard|Silkbreeze|Sprawl|Torrid";
	private static final String WATER = String.join("|", SPOOKY, WINTER, SHARKS, BAYOU, LOTUS, MARSH, CANYON,
			"Blue Ringed Octopus|Frog Man|Inkling|Manta Ray|Snapping Turtle|Wiki Tiki|Hub Guardian|Outpost Protector|Sea (?:Archer|Leech|Walker|Witch)|Water Hydra",
			"Carrot King|Catfish|Rider of the Deep|Squid|Water Worm|fishing treasure");
	private static final String LAVA = "Thunder|Fiery Scuttler|Fire Eel|Fireproof Witch|Fried Chicken|Lava Flame|Lava Leech|Lord Jawbus|Magma Pillar|Magma Slug|Moogma"
			+ "|Pyroclastic Worm|Ragnarok|Taurus|Volcanic Snail|Plhlegblast|Flaming Worm|Lava Blaze|Lava Pigman|Stridersurfer|in lava";

	/**
	 * A line is a sub category and what its items have to match: the name of a source, or the ID after a hash sign. An item
	 * that matches is also in the category itself.
	 */
	private static final String RULES = """
			@dyes
			Slayer = Inferno Demonlord|Archfiend Dice|Voidgloom|Revenant Horror|Sven Pack|Tarantula|Riftstalker
			Mythological Ritual = Minotaur
			Dungeons and Kuudra = Floor|Dungeon secrets|Kuudra
			Fishing = Reindrake|Lord Jawbus|Phantom Fisher|fishing treasure
			Mining = Crystal Nucleus|Corpse|Suspicious Scrap|Commissions
			Garden and foraging = Garden visitor|Beetle|Tree Gifts|trapper|critters
			Mobs = Bladesoul|Runic|Zealot|Bacte
			Events = Red Gift|Experiments|Raffle|Grim Reaper|Reindrake
			Shops, auctions and brewing = [Ss]hop|Dark Auction|Brewing
			@diana
			Minos Inquisitor = Minos Inquisitor
			King Minos = King Minos
			Manticore = Manticore
			Sphinx = Sphinx
			Champion and Minotaur = Minos Champion|Minotaur
			Burrow treasure = Griffin Burrows
			@blaze
			Tier IV = Inferno Demonlord IV\\b
			Tier I to III = Inferno Demonlord I{1,3}\\b
			Dice = ^Archfiend Dice|#high_class_archfiend_dice
			@enderman
			Tier IV = Voidgloom Seraph IV\\b
			Tier I to III = Voidgloom Seraph I{1,3}\\b
			@revenant
			Tier V = Revenant Horror V\\b
			Tier IV = Revenant Horror IV\\b
			Tier I to III = Revenant Horror I{1,3}\\b
			Ghouls = Ghoul
			@wolf
			Tier V = Sven Packmaster V\\b
			Tier IV = Sven Packmaster IV\\b
			Tier I to III = Sven Packmaster I{1,3}\\b
			@spider
			Tier V = Tarantula Broodfather V\\b
			Tier IV = Tarantula Broodfather IV\\b
			Tier I to III = Tarantula Broodfather I{1,3}\\b
			@vampire
			Tier V = Riftstalker Bloodfiend V\\b
			Tier IV = Riftstalker Bloodfiend IV\\b
			Tier I to III = Riftstalker Bloodfiend I{1,3}\\b
			@dungeons
			Floor VII = Floor VII,
			Floor VI = Floor VI,
			Floor V = Floor V,
			Floor IV = Floor IV,
			Floor III = Floor III,
			Floor I = Floor I,
			Master Mode = Master Mode
			Mobs and secrets = Frozen Adventurer|Dungeon secrets|Skeletor
			@kuudra
			Infernal = Infernal Kuudra|Kuudra and above
			Fiery = Fiery Kuudra|Kuudra and above
			Burning = Burning Kuudra
			Hot = Hot Kuudra
			Basic = Basic Kuudra
			@mining
			Crystal Nucleus = Crystal Nucleus
			Glacite corpses = Corpse
			Mobs = \\bScatha\\b|Glacite (?:Bowman|Walker)|Miner Zombie|Miner Skeleton
			Commissions and fossils = Commissions|Suspicious Scrap
			@fishing
			Water fishing = {water}
			Lava fishing = {lava}
			Trophy fish = trophy fish
			Trophy frogs = trophy frog
			Fishing treasure = fishing treasure
			Hotspots = Blue Ringed Octopus|Fiery Scuttler|Fireproof Witch|Fried Chicken|Frog Man|Inkling|Magma Pillar|Manta Ray|Ragnarok|Snapping Turtle|Volcanic Snail|Wiki Tiki
			Backwater Bayou = {bayou}
			Lotus Atoll = {lotus}
			Galatea = {marsh}|Stridersurfer|{canyon}
			Fishing Festival = {sharks}
			Spooky Festival = {spooky}
			Winter = {winter}
			@farming
			Garden visitors = [Vv]isitor
			Pests = Beetle|Field Mouse
			Crops and Greenhouse = Greenhouse|grown crop
			Trapper = trapper
			@foraging
			Tree gifts = Tree Gifts
			Mobs and critters = Beeheemoth|critters
			@crimson
			Mini bosses = Barbarian Duke X|Mage Outlaw|Bladesoul|Ashfang
			Lava fishing = {lava}
			Trophy fish = trophy fish
			@dragons
			Dragons = Dragon\\b
			End Stone Protector = End Stone Protector
			Endermen and other mobs = Zealot|Obsidian Defender
			@events
			Experiments = Experiments
			Winter = Red Gift|Reindrake
			Spooky Festival = Grim Reaper|Headless Horseman
			The Rift = Bacte
			Mobs everywhere = Sneaky Creeper|Runic|Any mob on
			Shops and more = [Ss]hop|Dark Auction|Raffle|Brewing
			""".replace("{water}", WATER).replace("{lava}", LAVA).replace("{spooky}", SPOOKY).replace("{winter}", WINTER).replace("{sharks}", SHARKS)
			.replace("{bayou}", BAYOU).replace("{lotus}", LOTUS).replace("{marsh}", MARSH).replace("{canyon}", CANYON);

	private record Sub(String name, Pattern pattern) {
	}

	private static final Map<Category, List<Sub>> SUBS = new LinkedHashMap<>();
	private static final Map<String, Map<Category, Set<String>>> BY_ITEM = new LinkedHashMap<>();
	private static final Map<Category, List<String>> NAMES = new LinkedHashMap<>();

	static {
		List<Sub> current = List.of();

		for (String line : RULES.lines().toList()) {
			if (line.startsWith("@")) {
				current = new ArrayList<>();
				SUBS.put(Category.byId(line.substring(1)), current);
			} else {
				String[] parts = line.split(" = ", 2);
				current.add(new Sub(parts[0], Pattern.compile(parts[1])));
			}
		}

		Registry.all().forEach(item -> BY_ITEM.put(item.id(), find(item)));

		for (Category category : Category.ALL) {
			List<String> names = new ArrayList<>(SUBS.get(category).stream().map(Sub::name).toList());
			names.add(OTHER);
			names.removeIf(name -> Registry.all().stream().noneMatch(item -> in(item, category, name)));
			NAMES.put(category, List.copyOf(names));
		}
	}

	private Sections() {
	}

	private static Map<Category, Set<String>> find(RngItem item) {
		List<String> about = Stream.concat(Stream.of("#" + item.id()), Sources.of(item).stream().flatMap(s -> s.from() != null ? Stream.of(s.from()) : s.mobs().stream())).toList();
		Map<Category, Set<String>> found = new LinkedHashMap<>();
		found.put(item.category(), new LinkedHashSet<>());

		SUBS.forEach((category, subs) -> {
			// Only dyes are dyes, wherever they drop.
			if (!category.id().equals("dyes") || item.category() == category) {
				subs.stream().filter(sub -> about.stream().anyMatch(text -> sub.pattern.matcher(text).find()))
						.forEach(sub -> found.computeIfAbsent(category, c -> new LinkedHashSet<>()).add(sub.name));
			}
		});

		if (found.get(item.category()).isEmpty()) {
			found.get(item.category()).add(OTHER);
		}

		return found;
	}

	private static Map<Category, Set<String>> get(RngItem item) {
		return BY_ITEM.getOrDefault(item.id(), Map.of(item.category(), Set.of(OTHER)));
	}

	/** Every category of an item, its own first. */
	public static List<Category> of(RngItem item) {
		return List.copyOf(get(item).keySet());
	}

	public static boolean in(RngItem item, Category category) {
		return get(item).containsKey(category);
	}

	/** @param sub one of {@link #names}, or null for the whole category */
	public static boolean in(RngItem item, Category category, String sub) {
		Set<String> subs = get(item).get(category);
		return subs != null && (sub == null || subs.contains(sub));
	}

	/** The sub categories that have items. */
	public static List<String> names(Category category) {
		return NAMES.get(category);
	}
}
