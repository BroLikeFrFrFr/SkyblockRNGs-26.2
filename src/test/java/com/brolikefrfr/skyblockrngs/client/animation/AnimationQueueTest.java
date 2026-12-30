package com.brolikefrfr.skyblockrngs.client.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;

class AnimationQueueTest {
	@TempDir
	Path folder;
	private final AnimationQueue queue = AnimationQueue.INSTANCE;
	private long now = 1000;

	@BeforeEach
	void start() {
		TestItems.start();
		Config config = new Config(folder);
		config.load();
		config.style.set(StyleOptions.SOUND, false);
		config.settings.set(Settings.QUICK, false);
		Config.use(config);
		queue.menuOpen = () -> false;
		queue.clear();
	}

	private static Drop test(String id) {
		return TestItems.drop(id, true);
	}

	private static Drop real(String id) {
		return TestItems.drop(id, false);
	}

	private void run(long millis) {
		for (long end = now + millis; now < end; now += 20) {
			queue.advance(now);
		}
	}

	private String showing() {
		return queue.current() == null ? null : queue.current().drop.key();
	}

	@Test
	void dropsPlayInOrderWithAGap() {
		queue.play(real("chimera"));
		queue.play(real("ender_slayer_7"));
		run(100);
		assertEquals("chimera_1", showing());
		assertEquals(1, queue.waiting());
		run(3000);
		assertNull(showing(), "short pause");
		run(300);
		assertEquals("ender_slayer_7", showing());
	}

	@Test
	void coinsAreShownAfterTheRevealAndBeforeTheNextDrop() {
		Config.get().settings.set(Settings.PRICE_UNKNOWN, true);
		queue.play(real("chimera"));
		run(100);
		queue.play(real("ender_slayer_7"));
		assertNull(queue.coins());
		run(3000);
		assertNull(showing());
		assertEquals("Unknown coins", queue.coins().text);
		run(500);
		assertNull(showing(), "the next drop waits for the coins");
		run(700);
		assertEquals("ender_slayer_7", showing());
		assertNull(queue.coins());
		run(3000);
		assertNotNull(queue.coins());
		run(1500);
		assertNotNull(queue.coins(), "longer when nothing is waiting");
		run(1000);
		assertFalse(queue.busy());
		Config.get().settings.set(Settings.COINS, false);
		queue.play(real("chimera"));
		run(3200);
		assertNull(queue.coins());
	}

	@Test
	void smallerDropsPlayFasterUnlessThePlayerChoseTheTiming() {
		Config config = Config.get();
		config.settings.set(Settings.QUICK, true);
		queue.play(real("chimera"));
		run(2400);
		assertEquals("chimera_1", showing());
		run(200);
		assertNull(showing(), "a 22M drop takes 2500 ms");
		queue.play(real("divans_alloy"));
		run(2900);
		assertEquals("divans_alloy", showing(), "a big one keeps its length");
		queue.clear();
		config.rule(Registry.find("chimera")).style.set(StyleOptions.DISPLAY, 1600);
		queue.play(real("chimera"));
		run(2900);
		assertEquals("chimera_1", showing(), "the player made it longer");
	}

	@Test
	void identicalWaitingDropsAreGrouped() {
		queue.play(real("ender_slayer_7"));
		run(50);
		queue.play(real("chimera"));
		queue.play(real("chimera"));
		assertEquals(1, queue.waiting());
		assertEquals(2, queue.waitingDrops().getFirst().quantity());
		Config.get().settings.set(Settings.QUEUE_GROUP, false);
		queue.play(real("chimera"));
		assertEquals(2, queue.waiting());
	}

	@Test
	void aFossilDyeWaitsUntilTheMenuIsClosed() {
		boolean[] open = {true};
		queue.menuOpen = () -> open[0];
		queue.play(real("fossil_dye"));
		run(2000);
		assertNull(showing(), "still in the Fossil Excavator");
		queue.play(real("chimera"));
		run(100);
		assertEquals("chimera_1", showing(), "other drops do not wait for it");
		run(6000);
		assertNull(showing());
		assertEquals(1, queue.waiting());
		open[0] = false;
		run(100);
		assertEquals("fossil_dye", showing());
		assertEquals(0, queue.waiting());
	}

	@Test
	void theQueueHasALimit() {
		Config.get().settings.set(Settings.QUEUE_LENGTH, 2).set(Settings.QUEUE_GROUP, false);

		for (int i = 0; i < 9; i++) {
			queue.play(real("chimera"));
		}

		assertEquals(2, queue.waiting());
	}

	@Test
	void testListsCanBeControlled() {
		queue.tests.start(List.of(test("chimera"), test("ender_slayer_7"), test("sharpness_7")));
		run(100);
		assertEquals("chimera_1", showing());
		assertEquals(1, queue.tests.position());
		assertEquals(3, queue.tests.size());
		queue.tests.skip();
		run(40);
		assertEquals("ender_slayer_7", showing());
		queue.tests.previous();
		run(40);
		assertEquals("chimera_1", showing());
		queue.tests.pause();
		float time = queue.current().time();
		run(4000);
		assertEquals(time, queue.current().time());
		queue.tests.resume();
		run(3700);
		assertEquals("ender_slayer_7", showing());
		queue.tests.restart();
		run(40);
		assertEquals("chimera_1", showing());
		queue.tests.stop();
		run(1000);
		assertNull(showing());
		assertFalse(queue.tests.running());
	}

	@Test
	void aRealDropInterruptsATestWhichThenContinues() {
		queue.tests.start(List.of(test("chimera"), test("ender_slayer_7")));
		run(200);
		queue.play(real("sharpness_7"));
		run(40);
		assertEquals("sharpness_7", showing());
		queue.tests.stop();
		assertEquals("sharpness_7", showing(), "test controls leave real drops alone");
		queue.tests.start(List.of(test("chimera")));
		assertEquals("sharpness_7", showing());
		run(3500);
		assertEquals("chimera_1", showing());
		assertTrue(queue.current().drop.test());
	}

	@Test
	void deletedDropsAreNotMixedWithRealOnesAndHaveNoCoins() {
		Config.get().settings.set(Settings.PRICE_UNKNOWN, true);
		queue.play(real("chimera"));
		run(100);
		queue.play(real("ender_slayer_7").withQuantity(2));
		queue.play(real("ender_slayer_7").asDeleted());
		queue.play(real("ender_slayer_7").withQuantity(2));
		assertEquals(2, queue.waiting());
		assertEquals(4, queue.waitingDrops().getFirst().quantity());
		queue.clear();
		queue.play(real("chimera").asDeleted());
		run(3100);
		assertNull(showing());
		assertNull(queue.coins());
	}
}