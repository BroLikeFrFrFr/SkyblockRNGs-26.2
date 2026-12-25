package com.brolikefrfr.skyblockrngs.client.mixin;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.gui.ItemListScreen;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.UiScreen;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

/** The menus of this mod have their own blur strength. The game's setting is never changed and still counts everywhere else. */
@Mixin(Options.class)
public class OptionsMixin {
	@ModifyReturnValue(method = "getMenuBackgroundBlurriness", at = @At("RETURN"))
	private int skyblockrngs$ownBlur(int original) {
		Minecraft minecraft = Minecraft.getInstance();

		// The options are read once before the interface exists.
		if (minecraft == null || minecraft.gui == null) {
			return original;
		}

		var screen = minecraft.gui.screen();
		if (screen instanceof UiScreen own) {
			return own.blur();
		}

		return screen instanceof RngsScreen || screen instanceof ItemListScreen ? Config.get().settings.integer(Settings.UI_BLUR) : original;
	}
}
