package com.brolikefrfr.skyblockrngs.client.animation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.rendering.text.TopLabel;
import com.brolikefrfr.skyblockrngs.client.sound.Sounds;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.Util;

/**
 * Plays reveals one after another. Real drops and previews are kept apart: a real drop interrupts a preview,
 * which starts again afterwards, and the preview controls never touch real drops.
 */
public final class AnimationQueue {
	public static final AnimationQueue INSTANCE = new AnimationQueue();

	private final List<Drop> waiting = new ArrayList<>();
	public final TestRun tests = new TestRun();
	private Playback current;
	private CoinPopup coins;
	private long nextAllowed;
	private long seed = System.nanoTime();
	/** Whether a chest or another menu of the server is open. Replaced in tests. */
	BooleanSupplier menuOpen = () -> Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?>;

	/** Adds a real drop. */
	public void play(Drop drop) {
		Values settings = Config.get().settings;

		if (current != null && current.drop.test()) {
			tests.interrupted();
			current = null;
		}

		if (coins != null && coins.drop.test()) {
			coins = null;
		}

		if (settings.on(Settings.QUEUE_GROUP)) {
			for (int i = 0; i < waiting.size(); i++) {
				Drop other = waiting.get(i);

				if (other.key().equals(drop.key()) && other.lootshare() == drop.lootshare() && other.deleted() == drop.deleted()) {
					waiting.set(i, other.withQuantity(other.quantity() + drop.quantity()));
					return;
				}
			}
		}

		if (waiting.size() < settings.integer(Settings.QUEUE_LENGTH)) {
			waiting.add(drop);
		}
	}

	/** Shows a past or test drop without counting it. */
	public void preview(Drop drop) {
		tests.single(drop);
	}

	public void preview(Drop drop, Values style) {
		tests.single(drop, style);
	}

	public void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		advance(Util.getMillis());

		if (current != null || coins != null) {
			Minecraft minecraft = Minecraft.getInstance();
			int width = graphics.guiWidth();
			int height = graphics.guiHeight();
			graphics.pose().pushMatrix();
			graphics.pose().identity();

			if (current != null) {
				current.draw(graphics, 0, 0, width, height);
			} else {
				coins.draw(graphics, minecraft.font, 1f / minecraft.getWindow().getGuiScale(), width, height);
			}

			TopLabel.draw(graphics, minecraft.font, (current != null ? current.drop : coins.drop).label(), width, height);
			graphics.pose().popMatrix();
		}
	}

	void advance(long now) {
		Values settings = Config.get().settings;

		if (current != null && current.finished()) {
			Playback ended = current;
			current = null;
			nextAllowed = now + settings.integer(ended.drop.test() ? Settings.TEST_GAP : Settings.QUEUE_DELAY);

			if (ended.drop.test()) {
				tests.finished();
			}

			coins = CoinPopup.after(ended, !waiting.isEmpty() || tests.running());
		}

		if (coins != null) {
			coins.advance(now);
			coins = coins.finished() ? null : coins;
		}

		if (current == null && coins == null) {
			if (!waiting.isEmpty()) {
				Drop drop = now >= nextAllowed ? ready() : null;

				if (drop != null) {
					waiting.remove(drop);
					start(drop, null);
				}
			} else if (now >= nextAllowed) {
				TestRun.Entry entry = tests.next();

				if (entry != null) {
					start(entry.drop(), entry.style());
				}
			}
		}

		if (current != null) {
			if (current.drop.test() && tests.paused()) {
				current.hold();
			} else {
				Playback playing = current;
				playing.advance(now, settings.num(Settings.SPEED), () -> {
					if (!playing.drop.test() || !settings.on(Settings.MUTE_TESTS)) {
						Sounds.play(playing.style);
					}
				});
			}
		}
	}

	/** The first drop that may play now. Some wait until the menu they came from is closed, and let others go first. */
	private Drop ready() {
		return waiting.stream().filter(d -> d.item() == null || !d.item().afterMenu() || !menuOpen.getAsBoolean()).findFirst().orElse(null);
	}

	/** @param style replaces the player's style, or null */
	private void start(Drop drop, Values style) {
		// A copy, so that editing settings does not change a reveal that is already running.
		current = new Playback(drop, (style != null ? style : Config.get().styleFor(drop.item())).flatten(), seed += 0x5DEECE66DL);

		if (style == null) {
			current.quick(Config.get());
		}
	}

	/** Ends the running preview so that the next one can start. Real drops are left alone. */
	void endPreview() {
		if (current != null && current.drop.test()) {
			current = null;
			nextAllowed = 0;
		}

		if (coins != null && coins.drop.test()) {
			coins = null;
			nextAllowed = 0;
		}
	}

	public Playback current() {
		return current;
	}

	/** The value that is shown after a reveal, or null. */
	public CoinPopup coins() {
		return coins;
	}

	/** Whether anything is showing or about to. */
	public boolean busy() {
		return current != null || coins != null || !waiting.isEmpty() || tests.running();
	}

	/** Real drops that are waiting. */
	public int waiting() {
		return waiting.size();
	}

	public List<Drop> waitingDrops() {
		return List.copyOf(waiting);
	}

	/** Skips whatever is showing. Used by the skip key. */
	public void skip() {
		if (coins != null) {
			coins = null;
		} else if (current != null && current.drop.test()) {
			tests.skip();
		} else {
			current = null;
		}
	}

	/** Removes everything, when leaving a world. */
	public void clear() {
		waiting.clear();
		tests.stop();
		current = null;
		coins = null;
		nextAllowed = 0;
	}
}
