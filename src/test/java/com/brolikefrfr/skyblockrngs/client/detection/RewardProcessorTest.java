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
	private final RewardProcessor processor = new RewardProcessor(inventory, drops::add);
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
}
