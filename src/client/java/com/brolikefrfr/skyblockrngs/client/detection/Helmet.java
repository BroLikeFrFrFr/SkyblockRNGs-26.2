package com.brolikefrfr.skyblockrngs.client.detection;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Knows whether the player wears the High Class Archfiend Helmet, which doubles half of all drops and deletes the others. */
public final class Helmet {
	public static final Helmet INSTANCE = new Helmet();
	private static final String ID = "HIGH_CLASS_ARCHFIEND_HELMET";
	/** The helmet may be taken off between a kill and its drop message. */
	private static final long TAKEN_OFF = 2000;
	/** Its message comes right after the drop message. Only drops that it does not touch wait this long. */
	private static final long WORN_WAIT = 1200;
	/** Too short to notice. In case the helmet was not recognised. */
	private static final long OTHER_WAIT = 100;

	private ItemStack last;
	private boolean worn;
	private long lastWorn = Long.MIN_VALUE / 2;

	private Helmet() {
	}

	void tick(Minecraft client, long now) {
		ItemStack stack = client.player == null ? ItemStack.EMPTY : client.player.getItemBySlot(EquipmentSlot.HEAD);

		// The server sends a new stack for every change, so the item is only read then.
		if (stack != last) {
			last = stack;
			worn = !stack.isEmpty() && ID.equals(ItemStacks.skyblockId(stack));
		}

		if (worn) {
			lastWorn = now;
		}
	}

	public boolean worn() {
		return worn;
	}

	/** How long a drop waits for the message of the helmet, in milliseconds. */
	long holdTime(long now) {
		return !Config.get().settings.on(Settings.HELMET) ? 0 : now - lastWorn <= TAKEN_OFF ? WORN_WAIT : OTHER_WAIT;
	}
}