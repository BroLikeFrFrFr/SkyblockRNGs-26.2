package com.brolikefrfr.skyblockrngs.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.detection.inventory.InventoryTracker;
import com.brolikefrfr.skyblockrngs.client.misc.MiscHud;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;

/** Notices when the server changed the inventory, so it does not have to be checked every tick, and the line above the hotbar. Read-only. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = {"handleContainerSetSlot", "handleContainerContent", "handleSetPlayerInventory"}, at = @At("TAIL"))
	private void skyblockrngs$inventoryChanged(CallbackInfo ci) {
		InventoryTracker.INSTANCE.markChanged();
		AccessoryBag.INSTANCE.markChanged();
	}

	@Inject(method = "setActionBarText", at = @At("TAIL"))
	private void skyblockrngs$actionBar(ClientboundSetActionBarTextPacket packet, CallbackInfo ci) {
		MiscHud.actionBar(packet.text());
	}
}
