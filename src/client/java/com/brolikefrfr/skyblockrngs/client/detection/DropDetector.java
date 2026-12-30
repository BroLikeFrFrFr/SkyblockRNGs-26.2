package com.brolikefrfr.skyblockrngs.client.detection;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.animation.AnimationQueue;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.chat.ChatMessage;
import com.brolikefrfr.skyblockrngs.client.detection.chat.RewardParser;
import com.brolikefrfr.skyblockrngs.client.detection.inventory.InventoryTracker;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.HelmetRoll;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.RewardProcessor;
import com.brolikefrfr.skyblockrngs.client.gui.Calculator;
import com.brolikefrfr.skyblockrngs.client.history.Checklist;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.util.Util;

/** Connects chat and the inventory with the queue. Messages of own drops can be hidden from chat after they were read. */
public final class DropDetector {
	private static final Pattern SACK_ITEM = Pattern.compile("^\\s*\\+(?<count>[\\d,]+) (?<name>.+?) \\(.+\\)\\s*$");
	/** The mob may die a moment after its drop message, and the chance of a dye may be a message of its own. Too short to notice. */
	private static final long SOURCE_WAIT = 150;
	/** A book that finds no free slot does not arrive, so there is nothing to wait for. */
	private static final int FULL_WAIT = 200;
	private static final RewardParser PARSER = new RewardParser();
	private static final RewardProcessor PROCESSOR = new RewardProcessor(InventoryTracker.INSTANCE, DropDetector::accept, DropDetector::expect,
			drop -> Math.max(Helmet.INSTANCE.holdTime(Util.getMillis()), SourceFinder.open(drop) ? SOURCE_WAIT : 0))
			.withOnlyBook(() -> Kills.INSTANCE.onlyBook(Util.getMillis()));
	private static Object level;
	private static boolean played;
	private static boolean dyeHidden;
	private static Component hidden;
	private static int warm;
	private static String lastDecision = "Nothing detected yet.";

	private DropDetector() {
	}

	public static void register() {
		// Runs before other mods, so that names changed by cosmetic mods are still read in their original form.
		var first = SkyblockRNGs.id("first");
		ClientReceiveMessageEvents.ALLOW_GAME.addPhaseOrdering(first, Event.DEFAULT_PHASE);
		ClientReceiveMessageEvents.ALLOW_GAME.register(first, (message, overlay) -> {
			Values settings = Config.get().settings;
			hidden = null;

			if (!overlay && settings.on(Settings.ENABLED) && (!settings.on(Settings.ONLY_SKYBLOCK) || SkyBlock.active())) {
				try {
					onMessage(message);
				} catch (RuntimeException e) {
					SkyblockRNGs.LOGGER.error("Could not read a chat message", e);
				}
			}

			return true;
		});

		// Hides the message after other mods, so that their drop trackers still see it.
		var last = SkyblockRNGs.id("last");
		ClientReceiveMessageEvents.ALLOW_GAME.addPhaseOrdering(Event.DEFAULT_PHASE, last);
		ClientReceiveMessageEvents.ALLOW_GAME.register(last, (message, overlay) -> overlay || hidden == null || message != hidden);
	}

	private static void onMessage(Component message) {
		Values settings = Config.get().settings;
		long now = Util.getMillis();
		Reward reward = PARSER.parse(ChatMessage.of(message, Minecraft.getInstance().getUser().getName(), now));
		HelmetRoll roll = settings.on(Settings.HELMET) ? PARSER.roll() : null;
		String plain = message.getString().replaceAll("\u00A7.", "");
		Kills.INSTANCE.read(plain, now);
		Place.INSTANCE.read(plain);
		AccessoryBag.INSTANCE.chat(plain);
		played = false;

		if (reward != null) {
			if (settings.on(Settings.DEBUG)) {
				SkyblockRNGs.LOGGER.info("[debug] Reward message: {}", reward);
			}

			PROCESSOR.onReward(reward, now, bookWait(settings), settings.on(Settings.DETECT_BOOKS));

			if (!PARSER.inList() && DropFilter.hidesMessage(reward, played, settings)) {
				hidden = message;
			}

			dyeHidden = hidden != null;
		} else if (RewardParser.tellsChance(plain) && PROCESSOR.onChance(plain, RewardParser.magicFind(plain))) {
			hidden = dyeHidden ? message : null;
		} else if (roll == null && settings.on(Settings.DETECT_SACKS) && message.getString().startsWith("[Sacks]")) {
			readSacks(message);
		}

		if (roll != null) {
			if (settings.on(Settings.DEBUG)) {
				SkyblockRNGs.LOGGER.info("[debug] Helmet message: {}", roll);
			}

			played = false;
			PROCESSOR.onRoll(roll, now, bookWait(settings), settings.on(Settings.DETECT_BOOKS));

			// Without an animation this message is the only sign of what the helmet did, so it stays.
			if (played && !settings.str(Settings.CHAT).equals("Show all")) {
				hidden = message;
			}
		}
	}

	/** How long to wait for a book in the inventory. Everything else is known from the message alone, also with a full inventory. */
	private static int bookWait(Values settings) {
		var player = Minecraft.getInstance().player;
		int wait = settings.integer(Settings.CORRELATE);
		return player != null && player.getInventory().getFreeSlot() < 0 ? Math.min(FULL_WAIT, wait) : wait;
	}

	/** Loads the pictures of one item per tick, so that the first reveal does not have to wait for a download. */
	private static void warmUp() {
		List<RngItem> items = Registry.all();

		if (warm < items.size()) {
			ItemStacks.prepare(ItemStacks.of(items.get(warm++)));
		}
	}

	/** The items are listed in the hover text of the message. */
	private static void readSacks(Component message) {
		message.visit((style, text) -> {
			if (style.getHoverEvent() instanceof HoverEvent.ShowText hover) {
				for (String line : hover.value().getString().replaceAll("\u00A7.", "").split("\n")) {
					Matcher matcher = SACK_ITEM.matcher(line);
					RngItem item = matcher.matches() ? Registry.byName(matcher.group("name"), -1, false) : null;

					if (item != null) {
						accept(new Drop(item, item.name(), item.rarityColor(), "SACK DROP!", item.rarityColor(), null,
								Integer.parseInt(matcher.group("count").replace(",", "")), null, Drop.Origin.SACK, false, false, null, null, null));
					}
				}

				return Optional.of(true);
			}

			return Optional.empty();
		}, net.minecraft.network.chat.Style.EMPTY);
	}

	public static void tick(Minecraft client) {
		long now = Util.getMillis();

		if (client.level != level) {
			level = client.level;
			InventoryTracker.INSTANCE.reset(now);
			PARSER.reset();
			PROCESSOR.reset();
			Place.INSTANCE.reset();
		}

		if (client.level != null) {
			Values settings = Config.get().settings;
			boolean active = settings.on(Settings.ENABLED) && (!settings.on(Settings.ONLY_SKYBLOCK) || SkyBlock.active());
			Helmet.INSTANCE.tick(client, now);
			var gains = InventoryTracker.INSTANCE.tick(client, now);

			if (active && client.player != null) {
				Kills.INSTANCE.tick(client, now);
				Place.INSTANCE.tick(client, now);
				warmUp();
			}

			if (!gains.isEmpty()) {
				PROCESSOR.onGains(gains, now, settings.on(Settings.DETECT_INVENTORY) && active);
			}

			PROCESSOR.tick(now);
		}
	}

	/** A drop that waits for the helmet. Whether its message is hidden is decided now. */
	private static void expect(Drop drop) {
		played |= DropFilter.reject(drop, Config.get(), Prices.INSTANCE.worth(drop)) == null;
	}

	/** Adds the mob or place it came from, when the game shows that. */
	public static Drop withSource(Drop drop) {
		long now = Util.getMillis();
		return SourceFinder.find(drop, drop.item() == null ? null : Kills.INSTANCE.source(drop.item(), now), Place.INSTANCE.text(Minecraft.getInstance(), now));
	}

	private static void accept(Drop found) {
		Config config = Config.get();
		Drop drop = withSource(found);
		Calculator.remember(drop);
		Double price = Prices.INSTANCE.total(drop);
		String reason = DropFilter.reject(drop, config, Prices.INSTANCE.worth(drop));
		lastDecision = drop.name() + (drop.source() == null || !drop.source().single() ? "" : " from " + drop.from()) + (drop.chance() > 0 ? ", " + RngItem.percent(drop.chance()) : "") + ": "
				+ (reason == null ? "shown" : "hidden, " + reason);

		if (config.settings.on(Settings.DEBUG)) {
			SkyblockRNGs.LOGGER.info("[debug] {}", lastDecision);
		}

		Checklist.INSTANCE.add(drop);

		if (!drop.deleted() && (reason == null || reason.equals(DropFilter.CHEAP))) {
			History.INSTANCE.add(drop, price);
		}

		if (reason == null) {
			played = true;
			AnimationQueue.INSTANCE.play(drop);
		}
	}

	/** Shown by the debug command. */
	public static String lastDecision() {
		return lastDecision;
	}
}
