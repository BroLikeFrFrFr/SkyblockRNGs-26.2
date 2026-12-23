package com.brolikefrfr.skyblockrngs.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;

@Mixin(PictureInPictureRenderer.class)
public interface PictureInPictureRendererAccessor {
	@Accessor("textureView")
	GpuTextureView skyblockrngs$textureView();
}
