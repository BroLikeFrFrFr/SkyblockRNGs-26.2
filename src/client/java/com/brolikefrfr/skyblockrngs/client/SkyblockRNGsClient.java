package com.brolikefrfr.skyblockrngs.client;

import java.util.function.Supplier;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.animation.AnimationQueue;
import com.brolikefrfr.skyblockrngs.client.commands.RngsCommands;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.detection.DropDetector;
import com.brolikefrfr.skyblockrngs.client.gui.MpPanel;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.history.Checklist;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.misc.MiscHud;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.rendering.ItemRenderer;
import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

public class SkyblockRNGsClient implements ClientModInitializer {
	private static final KeyMapping.Category KEYS = KeyMapping.Category.register(SkyblockRNGs.id("keys"));
	// Unbound by default so that they never clash with another mod.
	private static final KeyMapping OPEN_KEY = new KeyMapping("key.skyblockrngs.open", InputConstants.UNKNOWN.getValue(), KEYS);
	private static final KeyMapping SKIP_KEY = new KeyMapping("key.skyblockrngs.skip", InputConstants.UNKNOWN.getValue(), KEYS);
	private static Supplier<Screen> nextScreen;

	/** Opens a screen on the next tick, after the chat screen that ran the command has closed. */
	public static void openNextTick(Supplier<Screen> screen) {
		nextScreen = screen;
	}

	@Override
	public void onInitializeClient() {
		Config.get().load();
		History.INSTANCE.load();
		Checklist.INSTANCE.load(History.INSTANCE.newest());
		AccessoryBag.INSTANCE.load();
		KeyMappingHelper.registerKeyMapping(OPEN_KEY);
		KeyMappingHelper.registerKeyMapping(SKIP_KEY);
		PictureInPictureRendererRegistry.register(context -> new ItemRenderer());
		HudElementRegistry.addLast(SkyblockRNGs.id("reveal"), AnimationQueue.INSTANCE::draw);
		MiscHud.register();
		MpPanel.register();
		DropDetector.register();
		RngsCommands.register();
		ClientTickEvents.END_CLIENT_TICK.register(SkyblockRNGsClient::tick);
	}

	private static void tick(Minecraft client) {
		DropDetector.tick(client);
		AccessoryBag.INSTANCE.tick(client);
		Prices.INSTANCE.tick(Util.getMillis());

		if (client.level == null) {
			AnimationQueue.INSTANCE.clear();
			nextScreen = null;
			return;
		}

		while (OPEN_KEY.consumeClick()) {
			nextScreen = () -> new RngsScreen(null);
		}

		while (SKIP_KEY.consumeClick()) {
			AnimationQueue.INSTANCE.skip();
		}

		if (nextScreen != null) {
			Screen screen = nextScreen.get();
			nextScreen = null;
			client.gui.setScreen(screen);
		}
	}
}
