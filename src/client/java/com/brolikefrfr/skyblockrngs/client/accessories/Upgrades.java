package com.brolikefrfr.skyblockrngs.client.accessories;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag.Owned;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.Tier;

/**
 * Works out what to do next for every accessory: buy, craft, upgrade or recombobulate it. The best way is the one that costs
 * the fewest coins for each Magical Power.
 */
public final class Upgrades {
	public static final String RECOMBOBULATOR = "RECOMBOBULATOR_3000";
	public static final String MARKET = "Auction House or Bazaar";
	/** Sold by NPCs for next to nothing, and not on the Bazaar. */
	private static final Map<String, Double> CHEAP = Map.of("CHEST", 100d, "MILK_BUCKET", 100d, "LAVA_BUCKET", 100d, "GOLD_SWORD", 100d, "LEAVES", 10d);

	/** Ingredients that are not called like their ID. */
	private static final Map<String, String> NAMES = """
			AGATHA_COUPON=Agatha's Coupon
			ARACHNE_FANG=Arachne's Fang
			BLOOD_SOAKED_COINS=Blood-Soaked Coins
			BLOOD_STAINED_COINS=Blood-Stained Coins
			COPPER=Brass
			DIVAN_POWDER_COATING=Divan's Powder Coating
			DIVER_FRAGMENT=Emperor's Skull
			ENCHANTED_COOKED_FISH=Enchanted Cooked Cod
			ENCHANTED_EYE_OF_ENDER=Enchanted Eye of Ender
			ENCHANTED_GOLD=Enchanted Gold Ingot
			ENCHANTED_GRILLED_PORK=Enchanted Cooked Porkchop
			ENCHANTED_IRON=Enchanted Iron Ingot
			ENCHANTED_NETHER_STALK=Enchanted Nether Wart
			ENCHANTED_PORK=Enchanted Raw Porkchop
			ENCHANTED_QUARTZ=Enchanted Nether Quartz
			ENCHANTED_RAW_FISH=Enchanted Raw Cod
			ENCHANTED_REDSTONE=Enchanted Redstone Dust
			ENDSTONE_ROSE=Wilted Rose
			EXCEEDINGLY_RARE_ENDER_ARTIFACT_UPGRADER=Exceedingly Rare Ender Artifact Upgrade
			FINE_RUBY_GEM=Fine Ruby Gemstone
			FLAWED_RUBY_GEM=Flawed Ruby Gemstone
			FRESHLY_MINTED_COINS=Freshly-Minted Coins
			GOBLIN_EGG_BLUE=Blue Goblin Egg
			GOLD_SWORD=Golden Sword
			GRIZZLY_BAIT=Grizzly Salmon
			LEAVES=Oak Leaves
			MAGMA_FISH_SILVER=Silver Magmafish
			METAL_HEART=Living Metal Heart
			MILLENIA_OLD_BLAZE_ASHES=Millennia-Old Blaze Ashes
			MIRIA_COUPON=Miria's Coupon
			NEARLY_WHOLE_CARROT=Nearly-Whole Carrot
			NETHER_STALK=Nether Wart
			ORB_OF_ENERGY=Orb of Energy
			PRE_DIGESTION_FISH=Pre-Digestion Fish
			REHEATED_GUMMY_POLAR_BEAR=Re-heated Gummy Polar Bear
			SHAME_CRUX=Shy Crux
			SPOOKY_SHARD=Spooky Fragment
			TOKEN_OF_THE_CENTURY=Token of the Century
			VISITORS_GRATITUDE=Visitors' Gratitude
			""".lines().map(line -> line.split("=")).collect(Collectors.toMap(line -> line[0], line -> line[1]));

	public enum Kind {
		BUY("Buy", "Buying"), CRAFT("Craft", "Crafting"), UPGRADE("Upgrade", "Upgrading"), RECOMBOBULATE("Recomb", "Recombobulating"), OTHER("Get", "Getting");

		public final String title;
		public final String doing;

		Kind(String title, String doing) {
			this.title = title;
			this.doing = doing;
		}
	}

	/** One thing that a recipe needs. @param coins for all of them, @param have whether it is in the accessory bag already */
	public record Part(String name, long amount, double coins, boolean have) {
	}

	/**
	 * One way to get more Magical Power.
	 *
	 * @param tier   the rarity it has afterwards
	 * @param before the rarity it has now, when it is the same accessory
	 * @param gain   more Magical Power than now
	 * @param coins  what it costs, or null when that is not known
	 * @param how    what is needed, in words
	 */
	public record Way(Kind kind, String id, String name, Tier tier, Tier before, int gain, Double coins, String how, List<Part> parts) {
		public boolean soulbound() {
			Accessory accessory = Accessory.byId(id);
			return accessory != null && accessory.soulbound();
		}

		/** Searches for it in the Auction House. Empty for what is soulbound, because nobody can sell it. */
		public String auction() {
			return soulbound() ? "" : "ahs " + name;
		}

		/** Shows how to make it, or empty when it has no recipe. */
		public String recipe() {
			Accessory accessory = Accessory.byId(id);
			return accessory == null || accessory.cost().isEmpty() || shop(accessory) ? "" : "recipe " + name;
		}

		/**
		 * Opens the Bazaar for the ingredient that the recipe needs the most of, or for the Recombobulator. Empty when nothing of it is sold
		 * there.
		 */
		public String bazaar(Predicate<String> onBazaar) {
			Accessory accessory = Accessory.byId(id);

			if (kind == Kind.RECOMBOBULATE) {
				return "bz Recombobulator 3000";
			}

			return accessory == null ? "" : accessory.cost().entrySet().stream().filter(e -> !e.getKey().equals("coins") && Accessory.byId(e.getKey()) == null && onBazaar.test(e.getKey()))
					.max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry.comparingByKey())).map(e -> "bz " + words(e.getKey())).orElse("");
		}

		public double each() {
			return coins == null ? Double.MAX_VALUE : coins / gain;
		}
	}

	/**
	 * What to do for one accessory line.
	 *
	 * @param current the one in the bag, or null
	 * @param ways    all ways, the best one first
	 */
	public record Upgrade(Owned current, List<Way> ways, int stage) {
		public Way best() {
			return ways.getFirst();
		}

		public Way way(Kind kind) {
			return ways.stream().filter(w -> w.kind == kind).findFirst().orElse(null);
		}

		/** Whether it needs a free slot in the bag. */
		public boolean extra() {
			return current == null;
		}

		/** Which way is better, and by how much. */
		public String verdict() {
			Way best = best();
			Way other = ways.size() > 1 && ways.get(1).coins != null ? ways.get(1) : null;

			if (best.coins == null) {
				return best.kind != Kind.OTHER ? "Its price is not known right now." : (best.soulbound() ? "It is soulbound" : "Nobody sells it right now") + ", so you have to get it yourself.";
			} else if (other == null) {
				return switch (best.kind) {
					case BUY -> "Buy it. That is the only way with a known price.";
					case RECOMBOBULATE -> "Recombobulate it. There is nothing better to upgrade it to.";
					default -> (best.soulbound() ? "It is soulbound, so " : "Nobody sells it right now, so ") + best.kind.title.toLowerCase() + " it.";
				};
			} else if (other.gain == best.gain) {
				double less = other.coins - best.coins;
				return less < 1 ? best.kind.doing + " costs the same as " + other.kind.doing.toLowerCase() + "."
						: best.kind.doing + " is " + Prices.format(less, false) + " cheaper than " + other.kind.doing.toLowerCase() + ".";
			}

			return best.kind.doing + " is better: " + Prices.format(best.each(), false) + " for each MP, " + other.kind.doing.toLowerCase() + " costs "
					+ Prices.format(other.each(), false) + ".";
		}
	}

	/** @param uses whether the owned accessory is part of it, @param keeps whether that one stays recombobulated */
	private record Made(double coins, boolean uses, boolean keeps) {
	}

	private final Function<String, Double> prices;

	private Upgrades(Function<String, Double> prices) {
		this.prices = prices;
	}

	/** The best accessory of every line. Only these give Magical Power. */
	public static Map<String, Owned> best(Collection<Owned> owned) {
		Map<String, Owned> best = new HashMap<>();
		owned.forEach(o -> best.merge(o.line(), o, (a, b) -> b.power() > a.power() || b.power() == a.power() && b.place() > a.place() ? b : a));
		return best;
	}

	public static int power(Collection<Owned> owned) {
		return best(owned).values().stream().mapToInt(Owned::power).sum();
	}

	/**
	 * @param prices coins for one item by its SkyBlock ID, or null
	 * @param known  the lines that can be judged. On a page that was not opened yet, the player may have a better one
	 * @return the best one first, those without a price last
	 */
	public static List<Upgrade> find(Collection<Owned> owned, Function<String, Double> prices, Predicate<String> known) {
		Upgrades upgrades = new Upgrades(prices);
		Map<String, Owned> best = best(owned);
		Map<String, List<Accessory>> lines = Accessory.lines();
		best.values().forEach(o -> lines.putIfAbsent(o.line(), List.of()));
		List<Upgrade> found = new ArrayList<>();
		lines.forEach((line, accessories) -> {
			Upgrade upgrade = known.test(line) ? upgrades.next(best.get(line), accessories) : null;

			if (upgrade != null) {
				found.add(upgrade);
			}
		});
		found.sort(Comparator.<Upgrade>comparingDouble(u -> u.best().each()).thenComparingInt(Upgrade::stage)
				.thenComparing(Comparator.<Upgrade>comparingInt(u -> u.best().gain).reversed()).thenComparing(u -> u.best().name));
		return found;
	}

	/**
	 * Every soulbound accessory that would still give more Magical Power, those for new players first. When several in a row have the
	 * same rarity, such as the Campfire badges, only the first of them does.
	 */
	public static List<Upgrade> soulbound(Collection<Owned> owned, Function<String, Double> prices, Predicate<String> known) {
		Upgrades upgrades = new Upgrades(prices);
		Map<String, Owned> best = best(owned);
		List<Upgrade> found = new ArrayList<>();
		Accessory.lines().forEach((line, accessories) -> {
			Owned current = best.get(line);
			int gain = 0;
			int stage = 0;

			for (Accessory a : known.test(line) ? accessories : List.<Accessory>of()) {
				if (!a.soulbound() || a.never() || current != null && a.place() <= current.place()) {
					continue;
				}

				int before = gain;
				List<Way> ways = upgrades.ways(a, current).stream().filter(w -> w.gain > before).sorted(Comparator.comparingDouble(Way::each)).toList();
				// Never before the one that it is made from.
				stage = Math.max(stage, a.stage());

				if (!ways.isEmpty()) {
					gain = ways.getFirst().gain;
					found.add(new Upgrade(current, ways, stage));
				}
			}
		});
		found.sort(Comparator.comparingInt(Upgrade::stage));
		return found;
	}

	/** Compares all ways to the most worthwhile accessory of one line with recombobulating the one that is there. */
	private Upgrade next(Owned current, List<Accessory> line) {
		List<Way> ways = new ArrayList<>();
		double least = 0;
		int stage = 0;

		for (Accessory a : line) {
			if (a.never() || current != null && a.place() <= current.place()) {
				continue;
			}

			List<Way> these = ways(a, current).stream().filter(w -> w.gain > 0).toList();
			double each = these.stream().mapToDouble(Way::each).min().orElse(Double.MAX_VALUE);

			if (!these.isEmpty() && (ways.isEmpty() || each < least)) {
				ways = new ArrayList<>(these);
				least = each;
				stage = a.stage();
			}
		}

		Way raise = current == null ? null : recombobulate(current);

		if (raise != null) {
			ways.add(raise);
		}

		ways.sort(Comparator.comparingDouble(Way::each));
		return ways.isEmpty() ? null : new Upgrade(current, List.copyOf(ways), stage);
	}

	private Way recombobulate(Owned owned) {
		Accessory known = Accessory.byId(owned.id());

		if (owned.recombobulated() || known != null && known.fixed()) {
			return null;
		}

		Tier tier = Accessory.raised(owned.tier());
		int gain = Accessory.power(owned.id(), tier) - owned.power();
		return gain <= 0 ? null : new Way(Kind.RECOMBOBULATE, owned.id(), owned.name(), tier, owned.tier(), gain, prices.apply(RECOMBOBULATOR), "Use a Recombobulator 3000 on it", List.of());
	}

	private List<Way> ways(Accessory a, Owned current) {
		int now = current == null ? 0 : current.power();
		int gain = Accessory.power(a.id(), a.tier()) - now;
		Double price = prices.apply(a.id());
		String where = MARKET;
		List<Part> parts = new ArrayList<>();
		Made made = make(a, current, 0, parts);
		List<Way> ways = new ArrayList<>();

		if (shop(a)) {
			// An NPC sells it, for a fixed price.
			if (made != null && (price == null || made.coins <= price)) {
				price = made.coins;
				where = a.how();
			}
		} else if (made != null) {
			// Crafting keeps the Recombobulator of the lower one.
			boolean raised = made.uses && made.keeps && current.recombobulated() && !a.fixed();
			Tier tier = raised ? Accessory.raised(a.tier()) : a.tier();
			String how = a.how() + (raised ? ". It stays recombobulated" : made.uses && current.recombobulated() ? ". The Forge removes its Recombobulator" : "");
			parts.sort(Comparator.comparing(Part::have).reversed().thenComparing(Comparator.comparingDouble(Part::coins).reversed()));
			ways.add(new Way(made.uses ? Kind.UPGRADE : Kind.CRAFT, a.id(), a.name(), tier, null, Accessory.power(a.id(), tier) - now, made.coins, how, List.copyOf(parts)));
		}

		if (price != null) {
			ways.add(new Way(Kind.BUY, a.id(), a.name(), a.tier(), null, gain, price, where, List.of()));
		}

		if (ways.isEmpty()) {
			ways.add(new Way(Kind.OTHER, a.id(), a.name(), a.tier(), null, gain, null, a.how(), List.of()));
		}

		return ways;
	}

	/** Whether it only costs coins, so that it is bought and not crafted. */
	public static boolean shop(Accessory a) {
		return a.cost().keySet().equals(Set.of("coins"));
	}

	/** "ENCHANTED_BONE" becomes "Enchanted Bone". */
	static String words(String id) {
		if (NAMES.containsKey(id)) {
			return NAMES.get(id);
		}

		StringBuilder text = new StringBuilder();

		for (String word : id.replaceAll(":\\d+$", "").toLowerCase().split("_")) {
			text.append(text.isEmpty() ? "" : " ").append(word.isEmpty() ? "" : word.substring(0, 1).toUpperCase()).append(word.isEmpty() ? "" : word.substring(1));
		}

		return text.toString();
	}

	/** What making it costs when the owned one is used, or null when a part has no price. @param parts gets what the recipe needs */
	private Made make(Accessory a, Owned current, int depth, List<Part> parts) {		if (a.cost().isEmpty() || depth > 12) {
			return null;
		}

		double sum = 0;
		boolean uses = false;
		boolean keeps = !a.forge();

		for (Map.Entry<String, Long> part : a.cost().entrySet()) {
			long amount = part.getValue();
			Accessory lower = Accessory.byId(part.getKey());

			if (lower == null || !lower.line().equals(a.line())) {
				Double price = part.getKey().equals("coins") ? (Double) 1d : prices.apply(part.getKey());
				price = price == null ? CHEAP.get(part.getKey()) : price;

				if (price == null) {
					return null;
				}

				sum += price * amount;
				parts.add(new Part(lower == null ? words(part.getKey()) : lower.name(), amount, price * amount, false));
				continue;
			}

			if (current != null && current.id().equals(lower.id())) {
				uses = true;
				amount--;
				parts.add(new Part(lower.name(), 1, 0, true));
			} else if (current != null && lower.place() > current.place()) {
				Made from = make(lower, current, depth + 1, new ArrayList<>());
				Double price = prices.apply(lower.id());

				if (from != null && from.uses && (price == null || from.coins <= price)) {
					uses = true;
					keeps &= from.keeps;
					sum += from.coins;
					amount--;
					parts.add(new Part(lower.name() + " (from yours)", 1, from.coins, false));
				}
			}

			if (amount > 0) {
				Double price = prices.apply(lower.id());
				Made from = make(lower, null, depth + 1, new ArrayList<>());
				double each = Math.min(price == null ? Double.MAX_VALUE : price, from == null ? Double.MAX_VALUE : from.coins);

				if (each == Double.MAX_VALUE) {
					return null;
				}

				sum += each * amount;
				parts.add(new Part(lower.name(), amount, each * amount, false));
			}
		}

		return new Made(sum, uses, keeps);
	}
}
