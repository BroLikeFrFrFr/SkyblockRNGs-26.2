package com.brolikefrfr.skyblockrngs.client.misc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** The descriptions are shortened from real items. */
class CooldownsTest {
	private static final List<Ability> WAND = Ability.read("GYROKINETIC_WAND", List.of("", "Ability: Gravity Storm  LEFT CLICK", "Create a large rift at", "Mana Cost: 1,200", "Cooldown: 30s", "",
			"Ability: Cells Alignment  RIGHT CLICK", "Apply Aligned to 4 nearby", "Mana Cost: 220", "Cooldown: 10s", "", "EPIC WAND"));
	private static final List<Ability> SWORD = Ability.read("SHADOW_FURY", List.of("Damage: +310", "Ability: Shadow Fury RIGHT CLICK", "Rapidly teleports you", "Cooldown: 15s", "LEGENDARY DUNGEON SWORD"));
	private final Cooldowns cooldowns = new Cooldowns();

	private List<String> rows(long now) {
		return cooldowns.rows(now, true, true).stream().map(r -> r.name() + " " + r.left()).toList();
	}

	@Test
	void readsTheDescription() {
		assertEquals(List.of(new Ability("GYROKINETIC_WAND", "Gravity Storm", true, false, false, 30_000), new Ability("GYROKINETIC_WAND", "Cells Alignment", false, true, false, 10_000)), WAND);
		assertEquals(15_000, SWORD.getFirst().cooldown());
		assertEquals(3_600_000, Ability.read("X", List.of("Ability: Call RIGHT CLICK", "Cooldown: 1h")).getFirst().cooldown());
		assertEquals(300_000, Ability.read("X", List.of("Ability: Call SNEAK RIGHT CLICK", "Cooldown: 5m")).getFirst().cooldown());
		assertTrue(Ability.read("X", List.of("Ability: Call SNEAK RIGHT CLICK", "Cooldown: 5m")).getFirst().sneak());
		assertTrue(Ability.read("X", List.of("Ability: Shoot RIGHT CLICK", "Shot Cooldown: 0.5s")).isEmpty(), "that is not the ability");
		assertTrue(Ability.read("X", List.of("Full Set Bonus: Something", "Cooldown: 5s")).isEmpty());
		assertTrue(Ability.read("X", List.of("Ability: Second Life", "Cooldown: 60s")).isEmpty(), "nothing is clicked");
	}

	@Test
	void everyClickHasItsOwnAbility() {
		cooldowns.hold(WAND, null);
		assertEquals(List.of("Gravity Storm 0", "Cells Alignment 0"), rows(0));
		cooldowns.click(true, false, 1000);
		cooldowns.click(false, false, 5000);
		assertEquals(List.of("Gravity Storm 25000", "Cells Alignment 9000"), rows(6000));
		cooldowns.click(true, false, 7000);
		assertEquals(List.of("Gravity Storm 24000", "Cells Alignment 8000"), rows(7000), "clicking again does not start it again");
		assertEquals(List.of("Gravity Storm 1000", "Cells Alignment 0"), rows(30_000));
		assertEquals(List.of("Gravity Storm 0", "Cells Alignment 0"), rows(31_000));
	}

	@Test
	void keepsRunningWhileAnotherItemIsHeld() {
		cooldowns.hold(SWORD, null);
		cooldowns.click(false, false, 0);
		cooldowns.click(true, false, 100);
		cooldowns.hold(WAND, null);
		assertEquals(List.of("Gravity Storm 0", "Cells Alignment 0", "Shadow Fury 5000"), rows(10_000));
		assertTrue(cooldowns.rows(10_000, false, false).isEmpty());
		cooldowns.hold(List.of(), null);
		assertEquals(1, rows(10_000).size());
		assertTrue(rows(15_000).isEmpty());
	}

	@Test
	void theGameCorrectsIt() {
		cooldowns.hold(SWORD, null);
		cooldowns.click(false, false, 0);
		cooldowns.chat("This ability is on cooldown for 7s.", 50);
		assertEquals(List.of("Shadow Fury 7000"), rows(50));
		cooldowns.click(false, false, 2050);
		cooldowns.chat("This ability is on cooldown for 5s.", 2100);
		assertEquals(List.of("Shadow Fury 4950"), rows(2100), "whole seconds do not make it jump");
		cooldowns.clear();
		cooldowns.hold(WAND, null);
		cooldowns.click(true, false, 0);
		cooldowns.actionBar("2,000/2,000\u2764   NOT ENOUGH MANA", 60);
		assertEquals(List.of("Gravity Storm 0", "Cells Alignment 0"), rows(60), "nothing happened");
	}

	@Test
	void theManaMessageStartsItToo() {
		cooldowns.hold(WAND, null);
		cooldowns.actionBar("2,000/2,000\u2764     -1,200 Mana (Gravity Storm)     800/2,000\u270E Mana", 0);
		cooldowns.actionBar("2,000/2,000\u2764     -1,200 Mana (Gravity Storm)     900/2,000\u270E Mana", 1000);
		assertEquals(List.of("Gravity Storm 28000", "Cells Alignment 0"), rows(2000));
		// A Mage has shorter cooldowns, so it can work again before the described time is over.
		cooldowns.actionBar("2,000/2,000\u2764     2,000/2,000\u270E Mana", 5000);
		cooldowns.click(true, false, 20_000);
		assertEquals("Gravity Storm 10000", rows(20_000).getFirst());
		cooldowns.actionBar("-1,200 Mana (Gravity Storm)", 20_050);
		assertEquals("Gravity Storm 30000", rows(20_050).getFirst());
	}

	@Test
	void timesAreShort() {
		assertEquals("4.5s", Cooldowns.time(4_460));
		assertEquals("10.0s", Cooldowns.time(9_999));
		assertEquals("12s", Cooldowns.time(11_100));
		assertEquals("1m 05s", Cooldowns.time(65_000));
		assertEquals("1h 00m", Cooldowns.time(3_600_000));
	}

	@Test
	void ragnarockTellsTheStrength() {
		Ragnarock axe = new Ragnarock();
		axe.hold(List.of("Damage: +270", "Strength: +250 (+50)", "", "Ability: Ragnarock RIGHT CLICK", "Channel for 3s and unleash all", "of your power, granting 1.5x this", "weapon's \u2741 Strength for 10s.",
				"Mana Cost: 500", "Cooldown: 20s"));
		axe.actionBar("-500 Mana (Ragnarock)   CASTING IN 3s", 0);
		assertEquals(3000, axe.casting(0));
		assertEquals(0, axe.left(0));
		axe.actionBar("CASTING IN 2s", 1000);
		axe.actionBar("CASTING IN 1s", 2000);
		assertEquals(500, axe.casting(2500));
		axe.actionBar("CASTING", 3000);
		assertEquals(0, axe.casting(3000));
		assertEquals(10_000, axe.left(3000));
		assertEquals("+375 Strength", axe.gained());
		axe.actionBar("CASTING", 5000);
		assertEquals(8000, axe.left(5000), "the same message again does not make it longer");
		axe.actionBar("CASTING", 13_500);
		assertEquals(0, axe.left(13_500));
	}

	@Test
	void aCancelledRagnarockGivesNothing() {
		Ragnarock axe = new Ragnarock();
		axe.hold(List.of("Strength: +100"));
		axe.actionBar("CASTING IN 3s", 0);
		axe.chat("Ragnarock was cancelled due to being hit!");
		assertEquals(0, axe.casting(100));
		assertEquals(0, axe.left(100));
		axe.actionBar("CASTING IN 3s", 20_000);
		axe.actionBar("CANCELLED", 21_000);
		assertEquals(0, axe.casting(21_000));
		assertEquals(0, axe.left(21_000));
		assertEquals("+1,012.5 Strength", Ragnarock.text(1012.5));
		assertFalse(Ragnarock.text(150).contains("."));
	}
}
