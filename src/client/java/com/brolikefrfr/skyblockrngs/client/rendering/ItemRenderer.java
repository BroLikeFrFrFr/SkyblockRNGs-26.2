package com.brolikefrfr.skyblockrngs.client.rendering;

import com.brolikefrfr.skyblockrngs.client.mixin.PictureInPictureRendererAccessor;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws an item as a real 3D object, the same way the game draws an activated Totem of Undying, but in
 * the interface layer. It never touches the camera, the held item or the vanilla Totem effect.
 */
public class ItemRenderer extends PictureInPictureRenderer<ItemRenderer.State> {
	/** @param scale size of one item block in interface pixels */
	public record State(ItemStackRenderState item, float rotX, float rotY, float rotZ, float opacity, float shiftX, float shiftY,
			int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {
	}

	/** Coordinates are plain interface pixels; the caller's pose is not used. */
	public static void draw(GuiGraphicsExtractor graphics, ItemStack stack, float centerX, float centerY, float halfArea, float scale,
			float rotX, float rotY, float rotZ, float opacity) {
		int half = Math.max(1, (int) Math.ceil(halfArea));
		int x0 = Math.round(centerX) - half;
		int y0 = Math.round(centerY) - half;
		ScreenRectangle scissor = graphics.scissorStack.peek();
		ScreenRectangle bounds = PictureInPictureRenderState.getBounds(x0, y0, x0 + half * 2, y0 + half * 2, scissor);

		if (bounds == null || opacity <= 0.003f || scale <= 0.05f) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		ItemStackRenderState item = new ItemStackRenderState();
		minecraft.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.FIXED, minecraft.level, null, 0);
		graphics.guiRenderState.addPicturesInPictureState(new State(item, rotX, rotY, rotZ, opacity,
				(centerX - Math.round(centerX)) / scale, (centerY - Math.round(centerY)) / scale, x0, y0, x0 + half * 2, y0 + half * 2, scale, scissor, bounds));
	}

	@Override
	public Class<State> getRenderStateClass() {
		return State.class;
	}

	@Override
	protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
		// The drawing area sits on whole pixels, so the rest of the position is added here to keep slow movement smooth.
		pose.translate(state.shiftX, state.shiftY, 0);
		pose.scale(1, -1, -1);
		// Items show their back at 0 degrees. The game's Totem animation also comes to rest half a turn further.
		pose.mulPose(Axis.YP.rotationDegrees(state.rotY + 180));
		pose.mulPose(Axis.XP.rotationDegrees(state.rotX));
		pose.mulPose(Axis.ZP.rotationDegrees(state.rotZ));
		// The light for flat items comes from the front, so the texture keeps its real brightness.
		Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_FLAT);
		state.item.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
	}

	/** Same as the original, with opacity. */
	@Override
	protected void blitTexture(State state, GuiRenderState gui) {
		int a = Math.round(state.opacity * 255);
		TextureSetup texture = TextureSetup.singleTexture(((PictureInPictureRendererAccessor) this).skyblockrngs$textureView(),
				RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));
		gui.addBlitToCurrentLayer(new BlitRenderState(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, texture, state.pose(),
				state.x0, state.y0, state.x1, state.y1, 0, 1, 1, 0, a << 24 | a << 16 | a << 8 | a, state.scissorArea, null));
	}

	@Override
	protected float getTranslateY(int height, int guiScale) {
		return height / 2f;
	}

	@Override
	protected String getTextureLabel() {
		return "skyblockrngs item";
	}
}
