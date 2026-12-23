package com.brolikefrfr.skyblockrngs.client.animation;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;

/** Drops that can be played without a running game. */
final class TestItems {
	private TestItems() {
	}

	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	/** Has an empty stack, because items only get their components when a world is loaded. */
	static Drop drop(String id, boolean test) {
		Drop d = Drop.test(Registry.find(id));
		return new Drop(d.item(), d.name(), d.nameColor(), d.title(), d.titleColor(), d.dropClass(), 1, null, d.origin(), false, false, null, ItemStack.EMPTY, test ? "TEST" : null);
	}
}
