package com.brolikefrfr.skyblockrngs.client.accessories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag.Owned;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Kind;
import com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.Upgrade;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.registry.Looks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.Tier;

class AccessoriesTest {
	@TempDir(cleanup = CleanupMode.NEVER)
	Path folder;
	private final AccessoryBag bag = new AccessoryBag();

	@BeforeEach
	void start() {
		Config config = new Config(folder);
		config.load();
		Config.use(config);
		bag.load();
	}

	private static Owned owned(String id) {
		Accessory a = Accessory.byId(id);
		return new Owned(id, a.name(), a.tier(), false);
	}

	private static Owned raised(String id) {
		Accessory a = Accessory.byId(id);
		return new Owned(id, a.name(), Accessory.raised(a.tier()), true);
	}

	/** Which ways there are for the accessory that something should be done with, by its best way. */
	private static Upgrade step(List<Upgrade> upgrades, String name) {
		return upgrades.stream().filter(u -> u.best().name().equals(name)).findFirst().orElse(null);
	}

	private static List<Upgrade> find(List<Owned> owned, Function<String, Double> prices) {
		return Upgrades.find(owned, prices, line -> true);
	}

	@Test
	void theListIsComplete() {
		assertTrue(Accessory.all().size() > 440, "" + Accessory.all().size());

		for (List<Accessory> line : Accessory.lines().values()) {
			Set<Integer> places = new HashSet<>();
			line.forEach(a -> assertTrue(places.add(a.place()), a.id() + " has the place of another one"));
		}

		for (Accessory a : Accessory.all().values()) {
			assertNotNull(Accessory.byId(a.line()), a.id());

			if (!a.never()) {
				assertFalse(a.how().isBlank(), a.id() + " says how to get it");
				assertFalse(a.how().matches(".*[{}\\[\\]<>|].*"), a.how());
				assertTrue(Registry.bySkyblockId(a.id()) != null || Looks.find(a.name()) != null, a.name() + " has a picture");
			}
		}

		assertEquals("WOLF_TALISMAN", Accessory.byId("WOLF_ARTIFACT").line());
		assertTrue(Accessory.byId("CRUX_TALISMAN_1").never(), "only works in the Rift");
		assertTrue(Accessory.byId("PANDORAS_BOX").fixed(), "cannot be recombobulated");
		assertEquals("SHADY_RING", Accessory.byName("Seal of the Family").line());
	}

	@Test
	void powerOfTheRarities() {
		assertEquals(3 + 8 + 16, Upgrades.power(List.of(owned("SKELETON_TALISMAN"), owned("WOLF_RING"), owned("REAPER_ORB"))));
		assertEquals(8, Upgrades.power(List.of(owned("WOLF_TALISMAN"), owned("WOLF_RING"))), "only the best one of a line");
		assertEquals(32, Upgrades.power(List.of(owned("HEGEMONY_ARTIFACT"))));
		assertEquals(44, Upgrades.power(List.of(raised("HEGEMONY_ARTIFACT"))));
		assertEquals(0, Accessory.power(Tier.SPECIAL));
	}

	@Test
	void readsTheRarityLine() {
		assertEquals(Tier.UNCOMMON, AccessoryBag.rarity("UNCOMMON ACCESSORY"));
		assertEquals(Tier.MYTHIC, AccessoryBag.rarity("a MYTHIC DUNGEON ACCESSORY a"));
		assertEquals(Tier.VERY_SPECIAL, AccessoryBag.rarity("VERY SPECIAL HATCESSORY"));
		assertEquals(Tier.DIVINE, AccessoryBag.rarity("SUPREME ACCESSORY"));
		assertNull(AccessoryBag.rarity("LEGENDARY DUNGEON SWORD"));
		assertNull(AccessoryBag.rarity("Click to sort your accessories"));
	}

	@Test
	void cheapestPowerComesFirst() {
		Map<String, Double> prices = Map.of("RECOMBOBULATOR_3000", 10e6, "WOLF_RING", 3e6, "ENCHANTED_BONE", 1000d, "WEAK_WOLF_CATALYST", 500_000d, "SLAYENT_RING", 24e6);
		List<Upgrade> found = find(List.of(owned("WOLF_TALISMAN"), owned("REAPER_ORB")), prices::get);
		Upgrade ring = step(found, "Wolf Ring");
		assertEquals(Kind.UPGRADE, ring.best().kind());
		assertEquals(514_000, ring.best().coins(), "the talisman is already there");
		assertEquals(3, ring.best().gain());
		assertFalse(ring.extra(), "it takes the slot of the talisman");
		assertEquals(3e6, ring.way(Kind.BUY).coins());
		assertEquals(10e6, ring.way(Kind.RECOMBOBULATE).coins());
		assertEquals("Wolf Talisman", ring.way(Kind.RECOMBOBULATE).name());
		assertEquals("Upgrading is 2.49M cheaper than buying.", ring.verdict());
		assertEquals(List.of("Wolf Talisman", "Weak Wolf Catalyst", "Enchanted Bone"), ring.best().parts().stream().map(Upgrades.Part::name).toList());
		assertTrue(ring.best().parts().getFirst().have());
		Upgrade orb = step(found, "Reaper Orb");
		assertEquals(Kind.RECOMBOBULATE, orb.best().kind());
		assertEquals(6, orb.best().gain());
		assertEquals(Tier.LEGENDARY, orb.best().before());
		assertEquals(Tier.MYTHIC, orb.best().tier());
		Upgrade slayent = step(found, "Slayen't Ring");
		assertTrue(slayent.extra() && slayent.best().gain() == 12 && slayent.best().kind() == Kind.BUY);
		List<Upgrade> priced = found.stream().filter(u -> u.best().coins() != null).toList();

		for (int i = 1; i < priced.size(); i++) {
			assertTrue(priced.get(i - 1).best().each() <= priced.get(i).best().each());
		}

		assertTrue(found.indexOf(ring) < found.indexOf(orb) && found.indexOf(orb) < found.indexOf(slayent));
		assertNull(found.getLast().best().coins(), "what cannot be bought comes last");
		assertTrue(found.stream().noneMatch(u -> u.best().name().startsWith("Crux")), "nothing for the Rift");
		assertEquals(found.size(), found.stream().map(u -> Accessory.line(u.best().id())).distinct().count(), "every line once");
	}

	@Test
	void saysWhichWayIsBetter() {
		Map<String, Double> prices = new HashMap<>(Map.of("RECOMBOBULATOR_3000", 3e6, "WOLF_RING", 400_000d, "ENCHANTED_BONE", 1000d, "WEAK_WOLF_CATALYST", 500_000d));
		Upgrade ring = step(find(List.of(owned("WOLF_TALISMAN")), prices::get), "Wolf Ring");
		assertEquals("Buying is 114k cheaper than upgrading.", ring.verdict());
		prices.put("RECOMBOBULATOR_3000", 300_000d);
		Upgrade talisman = step(find(List.of(owned("WOLF_TALISMAN")), prices::get), "Wolf Talisman");
		assertEquals("Recombobulating is 100k cheaper than buying.", talisman.verdict());
		// Legendary to Mythic gives 6 for the same coins as the 3 of the ring.
		Upgrade orb = step(find(List.of(owned("REAPER_ORB")), prices::get), "Reaper Orb");
		assertEquals("Recombobulate it. There is nothing better to upgrade it to.", orb.verdict());
		prices.keySet().removeIf(id -> !id.equals("ENCHANTED_BONE") && !id.equals("WEAK_WOLF_CATALYST"));
		assertEquals("Nobody sells it right now, so upgrade it.", step(find(List.of(owned("WOLF_TALISMAN")), prices::get), "Wolf Ring").verdict());
	}

	@Test
	void recombobulatorsStayWhenCraftingButNotInTheForge() {
		Map<String, Double> prices = Map.of("RECOMBOBULATOR_3000", 10e6, "ENCHANTED_BONE", 1000d, "WEAK_WOLF_CATALYST", 500_000d, "REFINED_TITANIUM", 1e6);
		List<Upgrade> found = find(List.of(raised("WOLF_TALISMAN"), raised("TITANIUM_TALISMAN")), prices::get);
		Upgrade ring = step(found, "Wolf Ring");
		assertEquals(Tier.EPIC, ring.best().tier());
		assertEquals(4, ring.best().gain());
		assertNull(ring.way(Kind.RECOMBOBULATE), "only once");
		assertNull(step(found, "Titanium Ring"), "a Rare one is not better than a recombobulated Uncommon one");
		Upgrade artifact = step(found, "Titanium Artifact");
		assertEquals(18e6, artifact.best().coins(), "through the ring, which would give nothing by itself");
		assertTrue(artifact.best().how().contains("removes its Recombobulator"), artifact.best().how());
	}

	@Test
	void ingredientsHaveTheirRealNames() {
		assertEquals("Nether Wart", Upgrades.words("NETHER_STALK"));
		assertEquals("Enchanted Bone", Upgrades.words("ENCHANTED_BONE"));
		assertEquals("Coins", Upgrades.words("coins"));
	}

	@Test
	void clicksOpenTheRightMenu() {
		Map<String, Double> prices = Map.of("RECOMBOBULATOR_3000", 10e6, "WOLF_RING", 3e6, "ENCHANTED_BONE", 1000d, "WEAK_WOLF_CATALYST", 500_000d, "SKELETON_TALISMAN", 55d);
		List<Upgrade> found = find(List.of(owned("WOLF_TALISMAN"), owned("REAPER_ORB")), prices::get);
		Upgrades.Way ring = step(found, "Wolf Ring").best();
		assertEquals("ahs Wolf Ring", ring.auction());
		assertEquals("recipe Wolf Ring", ring.recipe());
		assertEquals("bz Enchanted Bone", ring.bazaar(id -> true), "it needs the most of it");
		assertEquals("bz Weak Wolf Catalyst", ring.bazaar(id -> !id.equals("ENCHANTED_BONE")));
		assertEquals("", ring.bazaar(id -> false));
		Upgrades.Way shop = step(found, "Skeleton Talisman").best();
		assertEquals("ahs Skeleton Talisman", shop.auction());
		assertEquals("", shop.recipe(), "it has no recipe");
		assertEquals("", shop.bazaar(id -> true), "coins are not on the Bazaar");
		Upgrades.Way orb = step(found, "Reaper Orb").best();
		assertEquals("ahs Reaper Orb", orb.auction());
		assertEquals("bz Recombobulator 3000", orb.bazaar(id -> true));
	}

	@Test
	void listsEverySoulboundOneThatIsNeeded() {
		List<Upgrade> all = Upgrades.soulbound(List.of(), id -> null, line -> true);
		Set<String> lines = new HashSet<>();
		Accessory.all().values().stream().filter(a -> a.soulbound() && !a.never()).forEach(a -> lines.add(a.line()));
		assertEquals(lines, all.stream().map(u -> Accessory.line(u.best().id())).collect(java.util.stream.Collectors.toSet()), "every line");
		assertTrue(lines.size() > 20 && all.stream().allMatch(u -> u.best().soulbound() && u.best().gain() > 0));
		assertEquals(5, all.stream().filter(u -> u.best().name().startsWith("Campfire")).count(), "one for each rarity");
		assertTrue(all.stream().anyMatch(u -> u.best().name().equals("Shady Ring")) && all.stream().anyMatch(u -> u.best().name().equals("Seal of the Family")), "also those that are crafted");
		assertTrue(all.stream().noneMatch(u -> u.best().name().equals("Wolf Talisman")));

		for (int i = 1; i < all.size(); i++) {
			assertTrue(all.get(i - 1).stage() <= all.get(i).stage());
		}

		Set<String> left = Upgrades.soulbound(List.of(owned("CAT_TALISMAN"), owned("WOLF_PAW")), id -> null, line -> true).stream().map(u -> u.best().name())
				.collect(java.util.stream.Collectors.toSet());
		assertFalse(left.contains("Cat Talisman") || left.contains("Wolf Paw"), "already there");
		assertTrue(left.contains("Lynx Talisman") && left.contains("Cheetah Talisman"));
		assertTrue(Upgrades.soulbound(List.of(), id -> null, line -> false).isEmpty(), "nothing on pages that were not opened");
		Upgrade paw = step(all, "Wolf Paw");
		assertEquals("", paw.best().auction(), "nobody can sell it");
		assertEquals("", paw.best().bazaar(id -> true) + paw.best().recipe());
		assertEquals("It is soulbound, so you have to get it yourself.", paw.verdict());
		assertEquals("recipe Seal of the Family", step(all, "Seal of the Family").best().recipe());
	}

	@Test
	void shopsAreForBuying() {
		Upgrade shop = step(find(List.of(), id -> null), "Skeleton Talisman");
		assertEquals(Kind.BUY, shop.best().kind());
		assertTrue(shop.best().how().contains("Merchant"), shop.best().how());
		Upgrade market = step(find(List.of(), Map.of("SKELETON_TALISMAN", 55d)::get), "Skeleton Talisman");
		assertEquals(55, market.best().coins());
		assertEquals(Upgrades.MARKET, market.best().how());
		assertEquals(1, market.ways().size());
	}

	@Test
	void severalOfTheLowerOne() {
		// Four Emperor's Talismans make a ring, and one of them is there.
		Upgrade ring = step(find(List.of(owned("EMPEROR_TALISMAN")), Map.of("EMPEROR_TALISMAN", 100d)::get), "Emperor's Ring");
		assertEquals(300, ring.best().coins());
		assertEquals(List.of(1L, 3L), ring.best().parts().stream().map(Upgrades.Part::amount).toList());
	}

	@Test
	void worksWithoutPrices() {
		List<Upgrade> found = find(List.of(owned("REAPER_ORB"), owned("PANDORAS_BOX")), id -> null);
		assertNull(step(found, "Reaper Orb").best().coins());
		assertNull(step(found, "Pandora's Box"), "it cannot be recombobulated");
		assertEquals(500, step(found, "Skeleton Talisman").best().coins(), "NPCs have fixed prices");
		assertEquals(1, found.stream().filter(u -> u.best().name().contains("Campfire") && !u.best().name().startsWith("Soul")).count(), "one step for each line");
	}

	@Test
	void onlyJudgesWhatItKnows() {
		bag.update(1, 2, List.of(owned("WOLF_TALISMAN")), Set.of("SLAYENT_RING"), 5);
		assertTrue(bag.knows("WOLF_TALISMAN") && bag.knows("SLAYENT_RING"));
		assertFalse(bag.knows("REAPER_ORB"), "it may be on the other page");
		List<Upgrade> found = Upgrades.find(bag.owned(), id -> 1000d, bag::knows);
		assertEquals(Set.of("WOLF_TALISMAN", "SLAYENT_RING"), found.stream().map(u -> Accessory.line(u.best().id())).collect(java.util.stream.Collectors.toSet()));
		bag.update(2, 2, List.of(), Set.of("BITS_TALISMAN"), 6);
		assertTrue(bag.knows("REAPER_ORB"), "every page was read, so it is missing");
	}

	@Test
	void aPageCanArriveInParts() {
		List<Owned> one = List.of(owned("WOLF_RING"), owned("REAPER_ORB"));
		List<Owned> two = List.of(owned("SKELETON_TALISMAN"));
		bag.update(1, 2, one, Set.of("BITS_TALISMAN"), 5);
		bag.update(2, 2, two, Set.of(), 6);
		int version = bag.version();
		bag.update(1, 2, one, Set.of("BITS_TALISMAN"), 7);
		assertEquals(version, bag.version(), "nothing is new");
		bag.update(1, 2, List.of(), Set.of(), 8);
		bag.update(1, 2, one.subList(0, 1), Set.of(), 9);
		assertFalse(bag.complete());
		bag.update(1, 2, one, Set.of("BITS_TALISMAN"), 10);
		assertTrue(bag.complete(), "the same as before");
		assertEquals(3, bag.owned().size());
	}

	@Test
	void twoOfOneLineOnDifferentPages() {
		// A talisman and its ring can both be in the bag. That does not mean that the order changed.
		bag.update(1, 2, List.of(owned("WOLF_TALISMAN")), Set.of(), 5);
		bag.update(2, 2, List.of(owned("WOLF_RING")), Set.of(), 6);
		assertTrue(bag.complete());
		bag.update(1, 2, List.of(owned("WOLF_TALISMAN")), Set.of(), 7);
		assertTrue(bag.complete());
		assertEquals(2, bag.owned().size());
		assertEquals(8, Upgrades.power(bag.owned()));
	}

	@Test
	void withoutPagesInTheTitle() {
		bag.update(1, -2, List.of(owned("WOLF_TALISMAN")), Set.of(), 5);
		assertEquals(List.of(2), bag.toOpen());
		bag.update(2, -3, List.of(owned("REAPER_ORB")), Set.of(), 6);
		assertEquals(List.of(3), bag.toOpen(), "the arrow told about a third page");
		bag.update(3, -3, List.of(), Set.of("BITS_TALISMAN"), 7);
		assertTrue(bag.complete());
		assertEquals(2, bag.owned().size());
	}

	/** What a new start of the game would read. */
	private AccessoryBag again() throws Exception {
		History.WRITER.submit(() -> { }).get();
		AccessoryBag next = new AccessoryBag();
		next.load();
		return next;
	}

	@Test
	void everyPageHasToBeOpened() throws Exception {
		assertFalse(bag.complete());
		assertEquals(0, bag.count());
		bag.update(1, 2, List.of(owned("WOLF_RING")), Set.of("REAPER_ORB"), 5);
		assertFalse(bag.complete());
		assertEquals(List.of(2), bag.toOpen());
		bag.update(2, 2, List.of(owned("SKELETON_TALISMAN")), Set.of("BITS_TALISMAN"), 6);
		assertTrue(bag.complete());
		AccessoryBag read = again();
		assertTrue(read.complete());
		assertEquals(Set.copyOf(bag.owned()), Set.copyOf(read.owned()));
		assertEquals(6, read.seen());

		// An upgrade takes the slot of the lower one, so the other page is still right.
		bag.update(1, 2, List.of(owned("WOLF_ARTIFACT"), owned("REAPER_ORB")), Set.of(), 7);
		assertTrue(bag.complete());
		assertEquals(3, bag.owned().size());

		// Taking it out again.
		bag.update(1, 2, List.of(owned("REAPER_ORB")), Set.of("WOLF_TALISMAN"), 8);
		assertTrue(bag.complete());
		assertEquals(2, bag.owned().size());
	}

	@Test
	void anotherOrderNeedsAnotherLook() {
		bag.update(1, 2, List.of(owned("WOLF_RING")), Set.of("REAPER_ORB"), 5);
		bag.update(2, 2, List.of(owned("SKELETON_TALISMAN")), Set.of("BITS_TALISMAN"), 6);
		bag.update(1, 2, List.of(owned("SKELETON_TALISMAN")), Set.of("REAPER_ORB"), 7);
		assertEquals(List.of(2), bag.toOpen());
		assertEquals(1, bag.owned().size(), "nothing is counted twice");
		bag.update(2, 2, List.of(owned("WOLF_RING")), Set.of("BITS_TALISMAN"), 8);
		assertTrue(bag.complete());
		assertEquals(2, bag.owned().size());
		bag.update(1, 3, List.of(), Set.of("REAPER_ORB"), 9);
		assertEquals(List.of(2, 3), bag.toOpen(), "a bag with more pages is a new start");
	}

	@Test
	void everyProfileHasItsOwnBag() throws Exception {
		bag.update(1, 1, List.of(owned("WOLF_RING")), Set.of(), 5);
		bag.chat("You are playing on profile: Strawberry (Co-op)");
		assertTrue(bag.complete(), "what was read before is from this profile");
		bag.chat("Your profile was changed to: Mango");
		assertFalse(bag.complete());
		assertFalse(again().complete());
		bag.chat("[MVP+] Someone: You are playing on profile: Strawberry");
		assertFalse(bag.complete(), "players cannot write that");
		bag.chat("You are playing on profile: Strawberry");
		assertTrue(bag.complete());
	}
}
