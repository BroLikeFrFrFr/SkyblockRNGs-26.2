package com.brolikefrfr.skyblockrngs.client.misc;

import java.util.List;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.animation.Playback;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Option;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.SkyBlock;
import com.brolikefrfr.skyblockrngs.client.gui.HudEditorScreen;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.util.Shapes;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The small displays of the page Miscellaneous. They only read the held item, the player's clicks and messages of the game. */
public final class MiscHud {
	/** A display that can be moved around. Its position is that of its middle, relative to the screen. */
	public enum Part {
		COOLDOWN("Item cooldowns", Settings.COOLDOWN, Settings.COOLDOWN_X, Settings.COOLDOWN_Y, Settings.COOLDOWN_SIZE),
		RAGNAROCK("Ragnarock Strength", Settings.RAGNAROCK, Settings.RAGNAROCK_X, Settings.RAGNAROCK_Y, Settings.RAGNAROCK_SIZE);

		public final String title;
		public final Option enabled;
		public final Option x;
		public final Option y;
		public final Option size;

		Part(String title, Option enabled, Option x, Option y, Option size) {
			this.title = title;
			this.enabled = enabled;
			this.x = x;
			this.y = y;
			this.size = size;
		}
	}

	public static final Cooldowns COOLDOWNS = new Cooldowns();
	public static final Ragnarock RAGNAROCK = new Ragnarock();
	private static final int ROW = 22;
	private static final int MOST_ROWS = 5;
	private static final int WHITE = 0xFFF5F5FA;
	private static final int GREY = 0xFFB4B4C0;
	private static final int GREEN = 0xFF74E6A0;
	private static final int YELLOW = 0xFFFFD479;
	private static final int RED = 0xFFFF6B6B;
	private static ItemStack last;
	private static Object level;
	private static boolean active;

	private MiscHud() {
	}

	public static void register() {
		HudElementRegistry.addLast(SkyblockRNGs.id("misc"), MiscHud::draw);
		ClientTickEvents.END_CLIENT_TICK.register(MiscHud::tick);
		// These only watch. PASS lets every click go on exactly as it would without the mod.
		UseItemCallback.EVENT.register((player, world, hand) -> used(player, world));
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> used(player, world));
		UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> used(player, world));
		ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
			if (active && clicks != 0) {
				COOLDOWNS.click(true, player.isShiftKeyDown(), Util.getMillis());
			}

			return false;
		});
		var first = SkyblockRNGs.id("first");
		ClientReceiveMessageEvents.ALLOW_GAME.addPhaseOrdering(first, Event.DEFAULT_PHASE);
		ClientReceiveMessageEvents.ALLOW_GAME.register(first, (message, overlay) -> {
			if (active) {
				read(message, overlay);
			}

			return true;
		});
	}

	private static InteractionResult used(Player player, Level world) {
		if (active && world.isClientSide()) {
			COOLDOWNS.click(false, player.isShiftKeyDown(), Util.getMillis());
		}

		return InteractionResult.PASS;
	}

	/** The game has a second kind of message for the line above the hotbar, which Fabric does not report. */
	public static void actionBar(Component message) {
		if (active) {
			read(message, true);
		}
	}

	private static void read(Component message, boolean overlay) {
		String plain = message.getString().replaceAll("\u00A7.", "");
		long now = Util.getMillis();

		if (overlay) {
			COOLDOWNS.actionBar(plain, now);
			RAGNAROCK.actionBar(plain, now);
		} else {
			COOLDOWNS.chat(plain, now);
			RAGNAROCK.chat(plain);
		}
	}

	private static void tick(Minecraft client) {
		if (client.level != level) {
			level = client.level;
			last = null;
			COOLDOWNS.clear();
			RAGNAROCK.clear();
		}

		Values settings = Config.get().settings;
		active = client.player != null && settings.on(Settings.ENABLED) && (settings.on(Settings.COOLDOWN) || settings.on(Settings.RAGNAROCK))
				&& (!settings.on(Settings.ONLY_SKYBLOCK) || SkyBlock.active());

		if (!active) {
			last = null;
			return;
		}

		ItemStack stack = client.player.getMainHandItem();

		// The server sends a new stack for every change, so the item is only read then.
		if (stack != last) {
			last = stack;
			String id = stack.isEmpty() ? null : ItemStacks.skyblockId(stack);
			List<String> lore = id == null || !stack.has(DataComponents.LORE) ? List.of()
					: stack.get(DataComponents.LORE).lines().stream().map(line -> line.getString().replaceAll("\u00A7.", "")).toList();
			COOLDOWNS.hold(id == null ? List.of() : Ability.read(id, lore), stack.copy());

			if (Ragnarock.ID.equals(id)) {
				RAGNAROCK.hold(lore);
			}
		}
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();

		// The editor draws examples in the same places.
		if (active && !(client.gui.screen() instanceof HudEditorScreen)) {
			for (Part part : Part.values()) {
				draw(graphics, client.font, part, graphics.guiWidth(), graphics.guiHeight(), false);
			}
		}
	}

	private static List<Cooldowns.Row> rows(boolean example) {
		if (example) {
			return List.of(new Cooldowns.Row("Giant's Slam", ItemStacks.of(Registry.find("giants_sword")), 12_400, 30_000));
		}

		Values settings = Config.get().settings;
		List<Cooldowns.Row> rows = COOLDOWNS.rows(Util.getMillis(), settings.on(Settings.COOLDOWN_READY), settings.on(Settings.COOLDOWN_KEEP));
		return rows.size() > MOST_ROWS ? rows.subList(0, MOST_ROWS) : rows;
	}

	private static String time(Cooldowns.Row row) {
		return row.left() <= 0 ? "Ready" : Cooldowns.time(row.left());
	}

	/** Width and height of the example in the editor, in units of which the screen is 360 high. */
	public static float[] size(Font font, Part part) {
		float size = Config.get().settings.num(part.size);
		return part == Part.COOLDOWN ? new float[] {width(font, rows(true)) * size, ROW * size} : new float[] {strengthWidth(font, "+375 Strength") * size, 26 * size};
	}

	private static int width(Font font, List<Cooldowns.Row> rows) {
		return 28 + rows.stream().mapToInt(r -> Math.max(font.width(r.name()), font.width(time(r)))).max().orElse(0);
	}

	private static float strengthWidth(Font font, String text) {
		return font.width(text) * 1.5f;
	}

	/** The pose must not be transformed. */
	public static void draw(GuiGraphicsExtractor graphics, Font font, Part part, float width, float height, boolean example) {
		Values settings = Config.get().settings;

		if (!settings.on(part.enabled)) {
			return;
		}

		float unit = height / Playback.HEIGHT * settings.num(part.size);
		graphics.pose().pushMatrix();
		graphics.pose().translate(width * (0.5f + settings.num(part.x)), height * (0.5f + settings.num(part.y)));
		graphics.pose().scale(unit, unit);

		if (part == Part.COOLDOWN) {
			cooldowns(graphics, font, rows(example));
		} else {
			ragnarock(graphics, font, example);
		}

		graphics.pose().popMatrix();
	}

	private static void cooldowns(GuiGraphicsExtractor graphics, Font font, List<Cooldowns.Row> rows) {
		int w = width(font, rows);
		int y = -ROW / 2;

		for (Cooldowns.Row row : rows) {
			int x = -w / 2;
			boolean ready = row.left() <= 0;
			int color = ready ? GREEN : row.left() < 3000 ? YELLOW : WHITE;
			Shapes.roundRect(graphics, x, y, w, ROW, 4, 0xA0121218);
			graphics.fakeItem(row.icon(), x + 3, y + 2);
			graphics.text(font, row.name(), x + 23, y + 2, GREY, true);
			graphics.text(font, time(row), x + 23, y + 11, color, true);

			if (!ready) {
				int line = Math.round((w - 6) * Math.min(1, row.left() / (float) row.total()));
				graphics.fill(x + 3, y + ROW - 2, x + 3 + line, y + ROW - 1, color);
			}

			y += ROW + 2;
		}
	}

	private static void ragnarock(GuiGraphicsExtractor graphics, Font font, boolean example) {
		long now = Util.getMillis();
		long left = example ? 8200 : RAGNAROCK.left(now);
		long casting = example ? 0 : RAGNAROCK.casting(now);

		if (casting > 0) {
			center(graphics, font, "Casting " + Cooldowns.time(casting), 0, 1, GREY);
		} else if (left > 0) {
			center(graphics, font, example ? "+375 Strength" : RAGNAROCK.gained(), -13, 1.5f, RED);
			center(graphics, font, Cooldowns.time(left), 3, 1, left < 3000 ? YELLOW : WHITE);
		}
	}

	private static void center(GuiGraphicsExtractor graphics, Font font, String text, float y, float scale, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(-font.width(text) * scale / 2, y);
		graphics.pose().scale(scale, scale);
		graphics.text(font, text, 0, 0, color, true);
		graphics.pose().popMatrix();
	}
}
