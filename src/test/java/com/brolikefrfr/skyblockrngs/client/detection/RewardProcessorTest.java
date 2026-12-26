package com.brolikefrfr.skyblockrngs.client.detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.brolikefrfr.skyblockrngs.client.detection.chat.ChatMessage;
import com.brolikefrfr.skyblockrngs.client.detection.chat.RewardParser;
import com.brolikefrfr.skyblockrngs.client.detection.inventory.InventoryTracker;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.RewardProcessor;

import net.minecraft.network.chat.Component;

/** Plays through whole situations with simulated messages and inventories. */
class RewardProcessorTest {
	private static final String BOOK = "RARE DROP! Enchanted Book (+208% ✯ Magic Find)";
	private static final String CHIMERA = "ULTIMATE_CHIMERA;1";
	private final InventoryTracker inventory = new InventoryTracker();
	private final List<Drop> drops = new ArrayList<>();
	private final List<Drop> expected = new ArrayList<>();
	private long hold;
	private final RewardProcessor processor = new RewardProcessor(inventory, drops::add, expected::add, drop -> hold);
	private final RewardParser parser = new RewardParser();
	private final Map<String, Integer> items = new HashMap<>();
	private long now = 10_000;
	private boolean menu;
	private boolean unannounced;

	@BeforeEach
	void join() {
		inventory.reset(0);
		inventory.update(Map.of(), 5000, false);
	}

	private void chat(String message) {
		var reward = parser.parse(ChatMessage.of(Component.literal(message), "Steve", now));

		if (reward != null) {
			processor.onReward(reward, now, 2500, true);
		}

		if (parser.roll() != null) {
			processor.onRoll(parser.roll(), now, 2500, true);
		}
	}

	private void give(String id, int count) {
		items.merge(id, count, Integer::sum);
		processor.onGains(inventory.update(Map.copyOf(items), now, menu), now, unannounced);
	}

	private void later(long millis) {
		now += millis;
		processor.tick(now);
	}

	private List<String> ids() {
		return drops.stream().map(Drop::key).toList();
	}

	@Test
	void identifiesABookThatArrivesAfterTheMessage() {
		chat(BOOK);
		assertTrue(drops.isEmpty());
		later(400);
		give(CHIMERA, 1);
		assertEquals(List.of("chimera_1"), ids());
		assertEquals("208%", drops.getFirst().magicFind());
		later(10_000);
		assertEquals(1, drops.size());
	}

	@Test
	void identifiesABookThatArrivesBeforeTheMessage() {
		give(CHIMERA, 1);
		later(200);
		chat(BOOK);
		assertEquals(List.of("chimera_1"), ids());
	}

	/** Both rarities of the Phoenix are red, so only the pet itself tells which one it is. */
	@Test
	void theItemTellsWhichPhoenixItWas() {
		unannounced = true;
		chat("\u00A7eWow! Steve found a \u00A7cPhoenix \u00A7epet!");
		assertTrue(drops.isEmpty());
		later(300);
		chat("\u00A76\u00A7lPET DROP! \u00A7cPhoenix");
		give("PHOENIX;8", 1);
		assertEquals(List.of("very_special_phoenix"), ids());
		later(200);
		chat("[MVP+] Steve has obtained [Lvl 1] \u00A7cPhoenix!");
		later(3000);
		assertEquals(1, drops.stream().filter(d -> d.item() != null).count());
	}

	@Test
	void aPhoenixInTheInventoryFirst() {
		give("PHOENIX;7", 1);
		later(100);
		chat("\u00A7eWow! Steve found a \u00A7cPhoenix \u00A7epet!");
		assertEquals(List.of("special_phoenix"), ids());
	}

	/** It goes to the stash when the inventory is full, and may be taken out moments later. */
	@Test
	void aPhoenixThatDoesNotArriveIsOneDrop() {
		unannounced = true;
		chat("\u00A7eWow! Steve found a \u00A7cPhoenix \u00A7epet!");
		later(2600);
		assertEquals(List.of("special_phoenix"), ids());
		later(1000);
		give("PHOENIX;8", 1);
		assertEquals(1, drops.size());
	}

	@Test
	void thePhoenixOfSomeoneElseIsNoDrop() {
		chat("\u00A7eWow! Alex found a \u00A7cPhoenix \u00A7epet!");
		later(5000);
		assertTrue(drops.isEmpty());
	}

	@Test
	void twoBooksAreTwoDrops() {
		chat(BOOK);
		give(CHIMERA, 1);
		later(500);
		chat(BOOK);
		give(CHIMERA, 1);
		assertEquals(List.of("chimera_1", "chimera_1"), ids());
	}

	@Test
	void anUnknownBookIsReportedWithoutGuessing() {
		chat(BOOK);
		later(2600);
		assertNull(drops.getFirst().item());
		assertEquals("Enchanted Book", drops.getFirst().name());
	}

	/** With a full inventory the book lies on the ground. The mob still tells which one it is, when it drops no other. */
	@Test
	void theMobTellsWhichBookItWas() {
		processor.withOnlyBook(() -> com.brolikefrfr.skyblockrngs.client.registry.Registry.find("chimera"));
		unannounced = true;
		chat(BOOK);
		later(50);
		assertTrue(drops.isEmpty());
		later(60);
		assertEquals(List.of("chimera_1"), ids(), "it does not wait for the whole time");
		later(4000);
		give(CHIMERA, 1);
		assertEquals(1, drops.size(), "picking it up later is not another drop");
	}

	@Test
	void aBoughtBookDoesNotExplainADrop() {
		menu = true;
		give(CHIMERA, 1);
		menu = false;
		later(300);
		chat(BOOK);
		later(3000);
		assertNull(drops.getFirst().item());
	}

	@Test
	void messageAndItemAreOneDrop() {
		unannounced = true;
		chat("INSANE DROP!  (Warden Heart) (+300% Magic Find)");
		later(300);
		give("WARDEN_HEART", 1);
		assertEquals(List.of("warden_heart"), ids());
	}

	@Test
	void theItemMayArriveBeforeItsMessage() {
		unannounced = true;
		give("WARDEN_HEART", 1);
		later(100);
		chat("INSANE DROP!  (Warden Heart) (+300% Magic Find)");
		assertEquals(List.of("warden_heart"), ids());
	}

	@Test
	void aDropMessageAndTheDyeAnnouncementAreOneDrop() {
		chat("RARE DROP! Celeste Dye");
		later(100);
		chat("WOW! Steve found a Celeste Dye!");
		assertEquals(List.of("celeste_dye"), ids());
	}

	@Test
	void aFossilDyeInTheExcavationListAndItsAnnouncementAreOneDrop() {
		chat("  EXCAVATION COMPLETE ");
		chat("    Tusk Fossil");
		chat("    Fossil Dye");
		later(100);
		chat("WOW! Steve found a Fossil Dye!");
		assertEquals(List.of("fossil_dye"), ids());
	}

	@Test
	void identicalMessagesInARowAreSeparateDrops() {
		chat("VERY RARE DROP!  (Judgement Core)");
		later(50);
		chat("VERY RARE DROP!  (Judgement Core)");
		assertEquals(List.of("judgement_core", "judgement_core"), ids());
	}

	@Test
	void newItemsWithoutAMessageAreOptional() {
		unannounced = true;
		give("WARDEN_HEART", 1);
		assertEquals(List.of("warden_heart"), ids());
		unannounced = false;
		give("JUDGEMENT_CORE", 1);
		assertEquals(1, drops.size());
	}

	@Test
	void movingItemsIsNotADrop() {
		unannounced = true;
		menu = true;
		give("WARDEN_HEART", 1);
		menu = false;
		assertTrue(drops.isEmpty(), "taken from a chest, storage, auction or trade");
		give("WARDEN_HEART", -1);
		later(5000);
		give("WARDEN_HEART", 1);
		assertTrue(drops.isEmpty(), "dropped and picked up again");
	}

	@Test
	void joiningAndChangingIslandSetsANewStart() {
		unannounced = true;
		inventory.reset(now);
		give("WARDEN_HEART", 1);
		now += 3500;
		give("ENDER_PEARL", 1);
		assertTrue(drops.isEmpty());
	}

	private static final String JACKPOT = "JACKPOT! You just DOUBLED a ";
	private static final String WOMP = "WOMP WOMP! You just DELETED a ";

	/** Name, amount and whether it was deleted, for example "chimera_1 x2" or "chimera_1 x1 deleted". */
	private List<String> results() {
		return drops.stream().map(d -> d.key() + " x" + d.quantity() + (d.deleted() ? " deleted" : "")).toList();
	}

	@Test
	void theHelmetDoublesOrDeletesTheDropBeforeItsMessage() {
		hold = 1200;
		chat("INSANE DROP!  (Warden Heart) (+300% Magic Find)");
		assertEquals(1, expected.size());
		assertTrue(drops.isEmpty(), "it waits for the helmet");
		later(50);
		chat(JACKPOT + "Warden Heart!");
		assertEquals(List.of("warden_heart x2"), results());
		assertEquals("INSANE DROP!", drops.getFirst().title());
		assertEquals("300%", drops.getFirst().magicFind());
		chat("INSANE DROP!  (Warden Heart) (+300% Magic Find)");
		chat(WOMP + "Warden Heart!");
		later(5000);
		assertEquals(List.of("warden_heart x2", "warden_heart x1 deleted"), results());
	}

	@Test
	void aDropThatTheHelmetDoesNotTouchPlaysAfterTheWait() {
		hold = 1200;
		chat("VERY RARE DROP!  (Judgement Core)");
		later(1100);
		assertTrue(drops.isEmpty());
		later(100);
		assertEquals(List.of("judgement_core x1"), results());
	}

	@Test
	void aDoubledChimeraIsShownHoweverItIsAnnounced() {
		for (long wait : new long[] {1200, 100}) {
			for (String name : List.of("Chimera!", "Chimera I!", "Enchanted Book (Chimera I)!")) {
				for (String drop : List.of("RARE DROP! Enchanted Book (Chimera I) (+208% Magic Find)", BOOK, "")) {
					drops.clear();
					processor.reset();
					hold = wait;
					now += 60_000;

					if (!drop.isEmpty()) {
						chat(drop);
					}

					chat(JACKPOT + name);
					later(100);
					give(CHIMERA, 1);
					later(100);
					give(CHIMERA, 1);
					later(10_000);
					assertEquals(List.of("chimera_1 x2"), results(), drop + " / " + name);
				}
			}
		}
	}

	@Test
	void theHelmetMayNotNameTheBookEither() {
		hold = 1200;
		chat(BOOK);
		chat(JACKPOT + "Enchanted Book!");
		later(300);
		give(CHIMERA, 2);
		assertEquals(List.of("chimera_1 x2"), results());
		later(20_000);
		drops.clear();
		chat(JACKPOT + "Enchanted Book!");
		later(300);
		give(CHIMERA, 2);
		assertEquals(List.of("chimera_1 x2"), results());
		later(20_000);
		drops.clear();
		chat(BOOK);
		chat(WOMP + "Enchanted Book (Chimera I)!");
		later(5000);
		assertEquals(List.of("chimera_1 x1 deleted"), results());
	}

	@Test
	void aBookThatArrivedFirstIsDoubledToo() {
		hold = 1200;
		give(CHIMERA, 1);
		chat(BOOK);
		chat(JACKPOT + "Chimera I!");
		later(5000);
		assertEquals(List.of("chimera_1 x2"), results());
	}

	@Test
	void theMessageOfTheHelmetIsEnough() {
		chat(JACKPOT + "Shattered Locket!");
		assertEquals(List.of("shattered_locket x2"), results());
		assertEquals("JACKPOT!", drops.getFirst().title());
		later(100);
		chat("RARE DROP! Shattered Locket");
		later(5000);
		assertEquals(1, drops.size(), "a drop message that comes later is the same drop");
	}

	@Test
	void twoLocketsBecomeFour() {
		hold = 1200;
		String header = "  VANGUARD CORPSE LOOT! ";
		// One message for both, a message for each, and messages before the end of the list.
		for (List<String> lines : List.of(List.of("    Shattered Locket x2", JACKPOT + "Shattered Locket x2!"),
				List.of("    Shattered Locket x2", JACKPOT + "Shattered Locket!", JACKPOT + "Shattered Locket!"),
				List.of("    Glacite Powder x500", JACKPOT + "Shattered Locket x2!", "    Shattered Locket x2"))) {
			drops.clear();
			now += 60_000;
			processor.tick(now);
			chat(header);
			lines.forEach(this::chat);
			later(5000);
			assertEquals(List.of("shattered_locket x4"), results(), lines.toString());
		}
	}

	@Test
	void eachOfTwoLocketsHasItsOwnLuck() {
		hold = 1200;
		chat("  VANGUARD CORPSE LOOT! ");
		chat("    Shattered Locket x2");
		chat(JACKPOT + "Shattered Locket!");
		chat(WOMP + "Shattered Locket!");
		later(5000);
		assertEquals(List.of("shattered_locket x2", "shattered_locket x1 deleted"), results());
	}

	@Test
	void aDyeIsAnnouncedTwiceButDroppedOnce() {
		hold = 1200;
		String wow = "WOW! [MVP+] Steve found a Frostbitten Dye!";
		String chance = "An unbelievable 1/50,000 (0.002%) chance! (+300 Magic Find)";
		String line = "Tragically, this item was DELETED by their High Class Archfiend Helmet!";
		String own = WOMP + "Frostbitten Dye!";

		for (List<String> lines : List.of(List.of(wow, chance, line, own), List.of(wow + "\n" + chance + "\n" + line, own), List.of(own, wow + "\n" + chance + "\n" + line),
				List.of(own, wow, chance, line), List.of(wow, chance, line), List.of(own), List.of(wow, own))) {
			drops.clear();
			now += 60_000;
			processor.tick(now);
			lines.forEach(this::chat);
			later(5000);
			assertEquals(List.of("frostbitten_dye x1 deleted"), results(), lines.toString());
		}
	}

	@Test
	void theDyeOfAnotherPlayerChangesNothing() {
		hold = 1200;
		chat("RARE DROP! Celeste Dye");
		chat("WOW! Alex found a Frostbitten Dye!");
		chat("Tragically, this item was DELETED by their High Class Archfiend Helmet!");
		chat("WOW! Alex found a Frostbitten Dye!\nTragically, this item was DELETED by their High Class Archfiend Helmet!");
		chat("Alex: " + JACKPOT + "Warden Heart!");
		later(5000);
		assertEquals(List.of("celeste_dye x1"), results());
	}

	@Test
	void changingIslandDoesNotLoseAHeldDrop() {
		hold = 1200;
		chat("VERY RARE DROP!  (Judgement Core)");
		processor.reset();
		assertEquals(List.of("judgement_core x1"), results());
	}

	@Test
	void aLateMessageOfTheHelmetAddsTheSecondOne() {
		chat("INSANE DROP!  (Warden Heart)");
		later(300);
		chat(JACKPOT + "Warden Heart!");
		assertEquals(List.of("warden_heart x1", "warden_heart x1"), results());
	}
}