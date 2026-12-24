package com.brolikefrfr.skyblockrngs.client.animation;

import java.util.ArrayList;
import java.util.List;

import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.TextOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.DropFilter;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.rendering.ItemRenderer;
import com.brolikefrfr.skyblockrngs.client.rendering.effects.Effects;
import com.brolikefrfr.skyblockrngs.client.rendering.particles.Particles;
import com.brolikefrfr.skyblockrngs.client.rendering.text.TextLine;
import com.brolikefrfr.skyblockrngs.client.util.Colors;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** One run of the reveal: a drop, its style and a clock. */
public final class Playback {
	/** Height of the layout grid. Positions and sizes are the same on every resolution and GUI scale. */
	public static final float HEIGHT = 360;
	/** Longest step per frame, so a lag spike pauses the reveal instead of skipping it. */
	static final long MAX_STEP = 100;
	/** How long to wait for a head texture before starting anyway. */
	private static final long TEXTURE_WAIT = 1500;
	private static final Pose POSE = new Pose();

	public final Drop drop;
	public final Values style;
	public final Motion motion;
	private final ItemStack icon;
	private final long seed;
	private List<TextLine> lines;
	private long lastTick = -1;
	private long waited;
	private boolean ready;
	private float time;
	private float rate = 1;

	public Playback(Drop drop, Values style, long seed) {
		this.drop = drop;
		this.style = style;
		this.seed = seed;
		motion = new Motion(style, seed);
		icon = drop.icon();
	}

	/** Shortens the reveal of cheaper and less rare drops, unless the player chose the timing. */
	public Playback quick(Config config) {
		if (config.settings.on(Settings.QUICK) && !config.ownTiming(drop.item()) && DropFilter.quick(drop, config.settings, Prices.INSTANCE.worth(drop))) {
			rate = Math.max(1, motion.duration() / config.settings.num(Settings.QUICK_LENGTH));
		}

		return this;
	}

	/** How much faster than its style this reveal plays. */
	public float rate() {
		return rate;
	}

	/** @param sound runs when the sound is due */
	public void advance(long now, float speed, Runnable sound) {
		long step = lastTick < 0 ? 0 : Math.max(0, Math.min(MAX_STEP, now - lastTick));
		lastTick = now;

		if (!ready) {
			waited += step;
			ready = waited >= TEXTURE_WAIT || ItemStacks.prepare(icon);
			return;
		}

		float before = time;
		time = Math.min(motion.duration(), time + step * speed * rate);
		float due = Math.min(style.num(StyleOptions.SOUND_AT), motion.duration());

		if (style.on(StyleOptions.SOUND) && time >= due && (before < due || before == 0 && due == 0 && time > 0)) {
			sound.run();
		}
	}

	/** Lets the clock continue from now after a pause. */
	public void hold() {
		lastTick = -1;
	}

	public void seek(float newTime) {
		time = Math.max(0, Math.min(motion.duration(), newTime));
		lastTick = -1;
	}

	public float time() {
		return time;
	}

	public boolean finished() {
		return time >= motion.duration();
	}

	/** Draws into an area given in plain interface pixels, so the pose must not be transformed. */
	public void draw(GuiGraphicsExtractor graphics, float left, float top, float width, float height) {
		if (time <= 0 || finished()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		Values settings = Config.get().settings;
		float unit = height / HEIGHT * style.num(StyleOptions.GROUP_SCALE);
		float centerX = left + width * (0.5f + style.num(StyleOptions.POS_X));
		float centerY = top + height * (0.5f + style.num(StyleOptions.POS_Y));
		motion.sample(time, POSE);
		float opacity = POSE.opacity * style.num(StyleOptions.GROUP_OPACITY);
		float x = centerX + POSE.x * unit;
		float y = centerY + POSE.y * unit;
		float size = style.num(StyleOptions.ITEM_SIZE) * unit;
		float shown = size * POSE.scale;
		int accent = color(StyleOptions.GLOW_SOURCE, StyleOptions.GLOW_COLOR);
		int particles = color(StyleOptions.PARTICLE_SOURCE, StyleOptions.PARTICLE_COLOR);

		Effects.screen(graphics, style, left, top, width, height, accent, opacity);
		Effects.panel(graphics, style, centerX, centerY, unit, accent, opacity);
		Effects.glow(graphics, style, time, x, y, shown, accent, opacity);

		if (!settings.on(Settings.LOW_PERFORMANCE)) {
			Effects.rays(graphics, style, time, x, y, shown, accent, opacity, seed);
		}

		Effects.ring(graphics, style, time - motion.appear, x, y, size, accent, opacity);
		graphics.nextStratum();
		float half = size * Math.max(1, motion.maxScale()) * 0.95f;
		ItemRenderer.draw(graphics, icon, x, y, half, shown * fill(icon), POSE.rotX, POSE.rotY, POSE.rotZ, opacity);
		mark(graphics, minecraft.font, x, y, shown, opacity);
		graphics.nextStratum();
		Particles.draw(graphics, style, settings, time, x, y, unit, size, particles,
				style.str(StyleOptions.PARTICLE_SOURCE).equals("Rainbow"), opacity, seed);

		float pixel = 1f / minecraft.getWindow().getGuiScale();

		for (TextLine line : lines()) {
			boolean screen = style.str(line.options.anchor).equals("Screen");
			float follow = line.follows() && !screen ? POSE.scale : 1;
			float textX = (screen ? left + width / 2 : centerX) + style.num(line.options.x) * unit * follow;
			float textY = (screen ? top + height / 2 : centerY) + style.num(line.options.y) * unit * follow;
			line.draw(graphics, minecraft.font, textX, textY, unit, pixel, time, motion.exitStart(), motion.disappear, style.num(StyleOptions.GROUP_OPACITY),
					POSE.scale, POSE.opacity, width * 0.94f);
		}
	}

	/** The amount in the corner of the item, like in an inventory, or what the helmet did. */
	private void mark(GuiGraphicsExtractor graphics, Font font, float x, float y, float shown, float opacity) {
		if (!drop.deleted() && drop.quantity() < 2 || opacity < 0.02f || shown < 1) {
			return;
		}

		String text = drop.deleted() ? "DELETED" : String.valueOf(drop.quantity());
		Component label = Component.literal(text).withStyle(ChatFormatting.BOLD);
		int width = font.width(label) - 1;
		// An item is 16 pixels wide in an inventory, a letter is 7 high.
		float letter = drop.deleted() ? shown * 1.15f / width : Math.min(shown * 0.36f / 7, shown * 0.8f / width);
		graphics.nextStratum();
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);

		if (drop.deleted()) {
			graphics.pose().rotate(-0.25f);
			graphics.pose().scale(letter, letter);
			graphics.pose().translate(-width / 2f, -3.5f);
		} else {
			graphics.pose().translate(shown * 0.52f, shown * 0.52f);
			graphics.pose().scale(letter, letter);
			graphics.pose().translate(-width, -7);
		}

		for (int side = 0; side < 9; side++) {
			// The middle is drawn last, on top of its edge.
			int dx = side == 8 ? 0 : (side < 4 ? side : side + 1) % 3 - 1;
			int dy = side == 8 ? 0 : (side < 4 ? side : side + 1) / 3 - 1;
			graphics.pose().pushMatrix();
			graphics.pose().translate(dx * 0.8f, dy * 0.8f);
			graphics.text(font, label, 0, 0, Colors.fade(side < 8 ? 0xFF101014 : drop.deleted() ? 0xFFFF5555 : 0xFFFFFFFF, opacity), false);
			graphics.pose().popMatrix();
		}

		graphics.pose().popMatrix();
	}

	/** Heads only fill half of an item's space, so they are enlarged to match flat items. */
	private static float fill(ItemStack stack) {
		return stack.has(DataComponents.PROFILE) && !hasCustomModel(stack) ? 1.55f : 1;
	}

	private static boolean hasCustomModel(ItemStack stack) {
		return stack.has(DataComponents.ITEM_MODEL) && !stack.get(DataComponents.ITEM_MODEL).equals(stack.getItem().components().get(DataComponents.ITEM_MODEL));
	}

	public List<TextLine> lines() {
		if (lines == null) {
			lines = new ArrayList<>();
			Minecraft minecraft = Minecraft.getInstance();

			for (TextOptions options : StyleOptions.TEXTS) {
				String text = style.on(options.enabled) ? Placeholders.fill(style.str(options.template), drop, minecraft.getUser().getName()) : null;

				if (text != null) {
					lines.add(new TextLine(options, style, drop, text, minecraft.font));
				}
			}
		}

		return lines;
	}

	private int color(Option source, Option fixed) {
		int rgb = switch (style.str(source)) {
			case "Item rarity" -> drop.rarityColor();
			case "Drop rarity" -> drop.titleColor();
			case "Fixed" -> style.color(fixed);
			case "Rainbow" -> Colors.hsv(time / 2500, 0.65f, 1);
			default -> drop.accentColor();
		};
		return Colors.visible(rgb);
	}
}
