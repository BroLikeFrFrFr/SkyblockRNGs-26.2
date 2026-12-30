package com.brolikefrfr.skyblockrngs.test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

import org.lwjgl.glfw.GLFW;

import com.brolikefrfr.skyblockrngs.client.accessories.Accessory;
import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.animation.AnimationQueue;
import com.brolikefrfr.skyblockrngs.client.animation.Playback;
import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.commands.RngsCommands;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.StyleOptions;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.Helmet;
import com.brolikefrfr.skyblockrngs.client.gui.ChecklistMenuScreen;
import com.brolikefrfr.skyblockrngs.client.gui.ChecklistScreen;
import com.brolikefrfr.skyblockrngs.client.gui.HudEditorScreen;
import com.brolikefrfr.skyblockrngs.client.gui.ItemListScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Calculator;
import com.brolikefrfr.skyblockrngs.client.gui.MpScreen;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Scope;
import com.brolikefrfr.skyblockrngs.client.gui.UiScreen;
import com.brolikefrfr.skyblockrngs.client.history.Checklist;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Looks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Sources;
import com.brolikefrfr.skyblockrngs.client.sound.Sounds;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.resources.Identifier;

/** Runs the mod in a real client. Screenshots are written to the run directory for review. */
public class RngsClientGameTest implements FabricClientGameTest {
	private static final AnimationQueue QUEUE = AnimationQueue.INSTANCE;
	private static final List<String> REQUESTED = List.of("mythological_dye", "archfiend_dye", "frostbitten_dye", "celeste_dye", "midnight_dye",
			"pearlescent_dye", "pure_black_dye", "pure_white_dye", "chimera", "chimera_1", "high_class_archfiend_dice", "high_class_dice",
			"judgement_core", "warden_heart", "overflux_capacitor", "necrons_handle", "dark_claymore", "divans_alloy", "shattered_locket", "legendary_scatha");

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			// So that everyone can watch. The game still draws in the size of the test.
			context.runOnClient(client -> client.getWindow().toggleFullScreen());
			context.getInput().resizeWindow(1280, 720);
			context.waitTicks(80);

			if (Boolean.getBoolean("rngs.icon")) {
				iconParts(context);
				return;
			}

			if (Boolean.getBoolean("rngs.modmenu")) {
				modMenu(context);
				return;
			}

			if (Boolean.getBoolean("rngs.speed")) {
				listSpeed(context);
				return;
			}

			if (Boolean.getBoolean("rngs.pack")) {
				context.takeScreenshot("start");
				context.waitTicks(100);
				hypixelPack(context);
				return;
			}

			if (Boolean.getBoolean("rngs.phoenix")) {
				phoenix(context, world);
				return;
			}

			if (Boolean.getBoolean("rngs.mp")) {
				magicalPower(context, world);
				return;
			}

			reveals(context);
			everyAnimation(context);
			commands(context);
			detection(context, world);
			mobs(context, world);
			tiers(context, world);
			helmet(context, world);
			trophies(context, world);
			fullInventory(context, world);
			misc(context, world);
			sections(context);
			customSounds(context);
			performance(context);
			listSpeed(context);
			menu(context);
			chances(context);
			hudEditor(context);
			itemList(context);
			checklists(context, world);
			looks(context, world);
			dyeYears(context);
			phoenix(context, world);
			magicalPower(context, world);
			sizes(context);
			hypixelPack(context);
		}

		// Outside a world there is no view to blur.
		context.runOnClient(client -> client.gui.setScreen(new RngsScreen(null)));
		context.waitTicks(4);
		fullscreen(context, context.computeOnClient(client -> (RngsScreen) client.gui.screen()), "fullscreen-no-world");
		context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
	}

	/** Pictures of real items for tools/generate-icon.ps1, on black and on white so that the background can be removed. */
	private static void iconParts(ClientGameTestContext context) {
		List<String> ids = List.of("warden_heart", "necrons_handle", "high_class_archfiend_dice", "judgement_core", "celeste_dye", "legendary_ender_dragon",
				"legendary_scatha", "chimera_1", "overflux_capacitor", "divans_alloy", "pearlescent_dye", "minos_relic");

		for (int background : new int[] {0xFF000000, 0xFFFFFFFF}) {
			context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.empty()) {
				@Override
				public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
					graphics.fill(0, 0, width, height, background);
				}

				@Override
				public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
					float cell = 240f / client.getWindow().getGuiScale();

					for (int i = 0; i < ids.size(); i++) {
						RngItem item = Registry.find(ids.get(i));
						var stack = ItemStacks.of(item).copy();
						stack.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
						boolean head = item.skin() != null;
						com.brolikefrfr.skyblockrngs.client.rendering.ItemRenderer.draw(graphics, stack, (i % 5 + 0.5f) * cell, (i / 5 + 0.5f) * cell, cell / 2,
								cell * (head ? 1.1f : 0.8f), head ? -20 : 0, head ? (i % 2 == 0 ? -30 : 30) : 0, 0, 1);
					}
				}
			}));
			context.waitTicks(40);
			context.takeScreenshot(background == 0xFF000000 ? "icon-black" : "icon-white");
		}
	}

	/** Only with Mod Menu installed: how this mod looks in its list. */
	private static void modMenu(ClientGameTestContext context) {
		context.runOnClient(client -> {
			try {
				var type = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
				client.gui.setScreen((net.minecraft.client.gui.screens.Screen) type.getConstructor(net.minecraft.client.gui.screens.Screen.class).newInstance((Object) null));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		context.waitTicks(20);
		context.getInput().typeChars("skyblockrngs");
		context.waitTicks(20);
		context.takeScreenshot("modmenu-search");
	}

	private static void command(ClientGameTestContext context, String command) {
		context.runOnClient(client -> client.player.connection.sendCommand(command));
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	private static <T> T read(ClientGameTestContext context, Supplier<T> value) {
		return context.computeOnClient(client -> value.get());
	}

	private static void clear(ClientGameTestContext context) {
		context.runOnClient(client -> QUEUE.clear());
	}

	private static String showing() {
		Playback current = QUEUE.current();
		return current == null ? null : current.drop.key();
	}

	/** Jumps to fixed moments, so that the pictures do not depend on the speed of the computer. */
	private static void shot(ClientGameTestContext context, String command, String name, float... times) {
		command(context, command);
		context.waitFor(client -> QUEUE.current() != null);

		for (float time : times) {
			context.runOnClient(client -> QUEUE.current().seek(time));
			context.takeScreenshot(name + (times.length > 1 ? "-" + (int) time : ""));
		}

		clear(context);
	}

	private static void reveals(ClientGameTestContext context) {
		// Every item can be turned into a stack and every head texture exists on Mojang's server.
		context.runOnClient(client -> Registry.all().forEach(ItemStacks::of));
		List<RngItem> all = Registry.all();
		context.waitFor(client -> all.stream().allMatch(i -> ItemStacks.prepare(ItemStacks.of(i))), 1200);
		shot(context, "srng test warden_heart", "timeline", 150, 300, 420, 520, 600, 700, 900, 1500, 2100, 2400, 2600, 2750, 2900);

		for (String id : List.of("necrons_handle", "mythological_dye", "celeste_dye", "pure_black_dye", "legendary_scatha", "high_class_dice", "chimera",
				"legendary_ender_dragon", "judgement_core", "divans_alloy", "overflux_capacitor", "dark_claymore", "minos_relic")) {
			shot(context, "srng test " + id, "item-" + id, 1500);
		}

		for (String preset : Presets.names()) {
			shot(context, "srng test preset " + preset, "preset-" + preset, 1300);
		}

		shot(context, "srng test lootshare celeste_dye", "lootshare", 1500);

		// The coins come after the reveal. Prices are switched to "Unknown" in case there is no internet.
		context.runOnClient(client -> Config.get().settings.set(Settings.PRICE_UNKNOWN, true));

		for (String id : List.of("warden_heart", "celeste_dye", "judgement_core")) {
			command(context, "srng test " + id);
			context.waitFor(client -> QUEUE.current() != null);
			context.runOnClient(client -> QUEUE.current().seek(1_000_000));
			context.waitFor(client -> QUEUE.coins() != null);
			context.runOnClient(client -> QUEUE.coins().seek(800));
			context.takeScreenshot("coins-" + id);
			clear(context);
		}

		context.runOnClient(client -> Config.get().settings.unset(Settings.PRICE_UNKNOWN));
	}

	/** Plays every drop once and takes a picture of it. */
	private static void everyAnimation(ClientGameTestContext context) {
		for (RngItem item : Registry.all()) {
			context.runOnClient(client -> {
				QUEUE.clear();
				QUEUE.preview(com.brolikefrfr.skyblockrngs.client.gui.Calculator.test(item));
			});
			context.waitFor(client -> item.id().equals(showing()));
			context.runOnClient(client -> QUEUE.current().seek(1500));
			context.takeScreenshot("every-" + item.id());
		}

		clear(context);
	}

	/** Drops that are not in the list, and messages from a real game log. */
	private static void looks(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		clear(context);
		tell(world, "\"CRAZY RARE DROP! (Paragon Shard) (+139 Magic Find)\"");
		context.waitFor(client -> "paragon_shard".equals(showing()));
		context.runOnClient(client -> QUEUE.current().seek(1500));
		context.takeScreenshot("look-paragon");
		clear(context);

		for (String line : List.of("OFFER ACCEPTED with Spaceman (SPECIAL)", "", "  REWARDS", "    +75 Garden Experience", "    +100k Farming XP", "    +100 Brass",
				"    \\u00a77\\u00a7cSpace Helmet", "    \\u00a77\\u00a76Overclocker 3000", "")) {
			tell(world, "\"" + line + "\"");
		}

		context.waitFor(client -> "space_helmet".equals(showing()));
		check(!read(context, () -> QUEUE.current().drop.test()), "the Space Helmet is a real drop");
		context.runOnClient(client -> QUEUE.current().seek(1500));
		context.takeScreenshot("look-space-helmet");
		context.waitTicks(10);
		check(read(context, QUEUE::waiting) == 0, "nothing else in the list plays");
		clear(context);

		for (String name : List.of("Primordial Shard", "Revenant Shard", "Molthorn Shard", "Zombie Soldier Shard", "Flora Shard", "Leech Supreme Fragment", "Rampart Leggings",
				"Fire Protection VI")) {
			tell(world, "\"CRAZY RARE DROP! (" + name + ") (+139 Magic Find)\"");
			context.waitFor(client -> name.toLowerCase(java.util.Locale.ROOT).equals(showing()));
			check(!read(context, () -> QUEUE.current().drop.icon().is(net.minecraft.world.item.Items.NETHER_STAR)), name + " has its own look");
			context.waitFor(client -> ItemStacks.prepare(QUEUE.current().drop.icon()), 200);
			context.runOnClient(client -> QUEUE.current().seek(1500));
			context.takeScreenshot("look-" + name.toLowerCase(java.util.Locale.ROOT).replace(' ', '-'));
			clear(context);
		}

		context.runOnClient(client -> Config.get().settings.unset(Settings.ONLY_SKYBLOCK));
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		wall(context, "look-shards", read(context, () -> Looks.names().stream().filter(n -> n.endsWith(" Shard") || n.endsWith(" Fragment")).sorted().toList()));
		context.getInput().resizeWindow(1280, 720);
		context.waitTicks(3);
	}

	/** Both rarities of the Phoenix: as a test, as a real drop with the pet, and in the item list. */
	private static void phoenix(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		clear(context);
		shot(context, "srng test phoenix", "phoenix-special", 300, 1000, 1500, 2600);
		shot(context, "srng test very_special_phoenix", "phoenix-very-special", 300, 1000, 1500, 2600);
		clear(context);
		String name = context.computeOnClient(client -> client.getUser().getName());
		tell(world, "\"\\u00a7eWow! Alex found a \\u00a7cPhoenix \\u00a7epet!\"");
		context.waitTicks(30);
		check(read(context, RngsClientGameTest::showing) == null, "the Phoenix of someone else plays nothing");

		for (String tier : List.of("SPECIAL", "VERY_SPECIAL")) {
			String id = tier.toLowerCase(java.util.Locale.ROOT) + "_phoenix";
			server(world, "clear @a");
			context.waitTicks(10);
			int before = read(context, History.INSTANCE::totalDrops);
			tell(world, "\"\\u00a7eWow! " + name + " found a \\u00a7cPhoenix \\u00a7epet!\"");
			context.waitTicks(4);
			server(world, "give @a minecraft:player_head[minecraft:custom_data={id:\"PET\",petInfo:'{\"type\":\"PHOENIX\",\"tier\":\"" + tier + "\",\"exp\":0.0}'}]");
			context.waitFor(client -> id.equals(showing()));
			check(!read(context, () -> QUEUE.current().drop.test()), "it is a real drop");
			context.runOnClient(client -> QUEUE.current().seek(1500));
			context.takeScreenshot("phoenix-real-" + tier.toLowerCase(java.util.Locale.ROOT).replace('_', '-'));
			clear(context);
			context.waitTicks(40);
			check(read(context, RngsClientGameTest::showing) == null && read(context, History.INSTANCE::totalDrops) == before + 1, "one drop is one animation");
		}

		context.runOnClient(client -> Config.get().settings.unset(Settings.ONLY_SKYBLOCK));
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		RngsScreen menu = openMenu(context);
		context.runOnClient(client -> menu.open("Items"));
		context.waitTicks(3);
		click(context, "Find an item");
		context.getInput().typeChars("phoenix");
		context.waitTicks(20);
		context.takeScreenshot("phoenix-list");

		for (String id : List.of("special_phoenix", "very_special_phoenix")) {
			context.runOnClient(client -> menu.edit(new Scope(null, Registry.find(id)), "Items"));
			context.waitTicks(20);
			context.takeScreenshot("phoenix-details-" + id.replace('_', '-'));
		}

		context.runOnClient(client -> {
			menu.edit(Scope.GLOBAL, "Items");
			client.gui.setScreen(null);
		});
		context.getInput().resizeWindow(1280, 720);
		context.waitTicks(3);
	}

	/** Many items next to each other. */
	private static void wall(ClientGameTestContext context, String name, List<String> names) {
		List<net.minecraft.world.item.ItemStack> stacks = context.computeOnClient(client -> names.stream().map(ItemStacks::named).toList());
		List<String> stars = new java.util.ArrayList<>();

		for (int i = 0; i < names.size(); i++) {
			if (stacks.get(i).is(net.minecraft.world.item.Items.NETHER_STAR)) {
				stars.add(names.get(i));
			}
		}

		check(stars.isEmpty(), "without a look: " + stars);
		context.waitFor(client -> stacks.stream().allMatch(ItemStacks::prepare), 1200);
		context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.Screen(net.minecraft.network.chat.Component.empty()) {
			@Override
			public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
				graphics.fill(0, 0, width, height, 0xFF20242C);
			}

			@Override
			public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
				int columns = (width - 8) / 20;

				for (int i = 0; i < stacks.size(); i++) {
					graphics.fakeItem(stacks.get(i), 6 + i % columns * 20, 6 + i / columns * 20);
				}
			}
		}));
		context.waitTicks(20);
		context.takeScreenshot(name);
		context.runOnClient(client -> client.gui.setScreen(null));
	}

	private static void dyeYears(ClientGameTestContext context) {
		SHOWN.clear();

		for (String command : List.of("srng dyes", "srng dyes year 535", "srng dyes year 1000", "srng dyes year 500", "srng dyes year 3", "snrg dyes year")) {
			command(context, command);
		}

		context.waitTicks(5);
		context.takeScreenshot("dye-years");
	}

	private static void commands(ClientGameTestContext context) {		int before = read(context, History.INSTANCE::totalDrops);

		for (String id : REQUESTED) {
			command(context, "skyblockrngs test " + id);
			context.waitFor(client -> Registry.find(id).id().equals(showing()));
		}

		for (String name : RngsCommands.NAMES) {
			clear(context);
			command(context, name + " test meter warden_heart");
			context.waitFor(client -> QUEUE.current() != null && QUEUE.current().drop.meter());
		}

		command(context, "srng test dyes");
		context.waitFor(client -> QUEUE.tests.size() == RngsCommands.group("dyes").size() && showing() != null);
		String first = read(context, RngsClientGameTest::showing);
		command(context, "srng test skip");
		context.waitFor(client -> showing() != null && !showing().equals(first));
		command(context, "srng test previous");
		context.waitFor(client -> first.equals(showing()));
		command(context, "srng test pause");
		context.waitFor(client -> QUEUE.tests.paused());
		command(context, "srng test resume");
		context.waitFor(client -> !QUEUE.tests.paused());
		command(context, "srng test restart");
		context.waitFor(client -> first.equals(showing()));
		command(context, "srng test stop");
		context.waitFor(client -> !QUEUE.tests.running() && showing() == null);

		for (String group : RngsCommands.GROUPS) {
			if (!group.equals("favourites")) {
				command(context, "srng test " + group);
				context.waitFor(client -> QUEUE.tests.size() == RngsCommands.group(group).size());
				clear(context);
			}
		}

		command(context, "srng disable celeste_dye");
		context.waitFor(client -> Boolean.FALSE.equals(Config.get().rule(Registry.find("celeste_dye")).enabled));
		command(context, "srng enable celeste_dye");
		context.waitFor(client -> Boolean.TRUE.equals(Config.get().rule(Registry.find("celeste_dye")).enabled));
		command(context, "srng favourite chimera");
		command(context, "srng test favourites");
		context.waitFor(client -> "chimera_1".equals(showing()));
		clear(context);
		command(context, "srng unfavourite chimera");
		command(context, "srng preset apply Mythic");
		context.waitFor(client -> Config.get().preset.equals("Mythic"));
		command(context, "srng preset save Test Copy");
		context.waitFor(client -> Presets.get("Test Copy") != null);
		command(context, "srng preset apply Classic");
		context.waitFor(client -> Config.get().preset.equals("Classic"));
		context.runOnClient(client -> Presets.delete("Test Copy"));
		command(context, "srng toggle");
		context.waitFor(client -> !Config.get().settings.on(Settings.ENABLED));
		command(context, "srng reload");
		context.waitTicks(3);
		check(!read(context, () -> Config.get().settings.on(Settings.ENABLED)), "the switch should be saved");
		command(context, "srng toggle");

		for (String other : List.of("help", "list", "list dyes", "list enabled", "list disabled", "preset list", "history", "stats", "debug", "version",
				"test sound entity.experience_orb.pickup", "test random", "test random dye", "test random slayer")) {
			command(context, "srng " + other);
		}

		for (String equation : List.of("calc 1.5m * 3 + 20k", "calc 200 + 10%", "calc 1 / 0", "calc")) {
			command(context, equation);
		}

		context.waitTicks(5);
		context.takeScreenshot("chat");
		clear(context);
		command(context, "srng debug simulate Alex: RARE DROP! Judgement Core");
		context.waitTicks(5);
		check(read(context, RngsClientGameTest::showing) == null, "player chat must not count");
		command(context, "srng debug simulate &6&lINSANE DROP!  &7(&dJudgement Core&7) &b(+236% Magic Find)");
		context.waitFor(client -> "judgement_core".equals(showing()));
		clear(context);
		check(read(context, History.INSTANCE::totalDrops) == before, "previews must not be counted");
	}

	private static void tell(TestSingleplayerContext world, String json) {
		world.getServer().runCommand("tellraw @a " + json);
	}

	private static final List<String> SHOWN = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final List<String> HIDDEN = new java.util.concurrent.CopyOnWriteArrayList<>();
	private static final List<String> SEEN_BY_MODS = new java.util.concurrent.CopyOnWriteArrayList<>();

	private static void watchChat() {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> SHOWN.add(message.getString()));
		ClientReceiveMessageEvents.GAME_CANCELED.register((message, overlay) -> HIDDEN.add(message.getString()));
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
			SEEN_BY_MODS.add(message.getString());
			return true;
		});
	}

	private static boolean has(List<String> messages, String part) {
		return messages.stream().anyMatch(m -> m.contains(part));
	}

	private static void detection(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(client -> watchChat());
		int before = read(context, History.INSTANCE::totalDrops);
		String name = context.computeOnClient(client -> client.getUser().getName());
		String heart = "[{text:\"INSANE DROP!  \",color:\"red\",bold:true},{text:\"(\",color:\"gray\"},{text:\"Warden Heart\",color:\"light_purple\"},{text:\") (+300% Magic Find)\",color:\"aqua\"}]";
		tell(world, heart);
		context.waitTicks(10);
		check(read(context, RngsClientGameTest::showing) == null, "nothing may happen outside SkyBlock");
		check(has(SHOWN, "Warden Heart") && !has(HIDDEN, "Warden Heart"), "chat is left alone outside SkyBlock");
		SHOWN.clear();
		SEEN_BY_MODS.clear();

		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		tell(world, heart);
		context.waitFor(client -> "warden_heart".equals(showing()));
		check(!read(context, () -> QUEUE.current().drop.test()), "this is a real drop");
		check(has(HIDDEN, "Warden Heart") && !has(SHOWN, "Warden Heart"), "the message is hidden and still plays the animation");
		check(has(SEEN_BY_MODS, "Warden Heart"), "other mods still get the message");
		clear(context);

		tell(world, "\"WOW! " + name + " found a Celeste Dye!\"");
		context.waitFor(client -> "celeste_dye".equals(showing()));
		clear(context);
		tell(world, "\"WOW! " + name + " found a Holly Dye!\"");
		context.waitFor(client -> "holly_dye".equals(showing()));
		clear(context);
		tell(world, "\"RARE DROP! Bowl of Fresh Air\"");
		context.waitTicks(10);
		check(read(context, RngsClientGameTest::showing) == null, "a cheap drop plays no animation");
		check(read(context, () -> History.INSTANCE.newest().getFirst().name()).equals("Bowl of Fresh Air"), "but it is in the history");
		context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
		tell(world, "\"WOW! " + name + " found a Fossil Dye!\"");
		context.waitTicks(20);
		check(read(context, RngsClientGameTest::showing) == null && read(context, QUEUE::waiting) == 1, "a Fossil Dye waits for the menu to close");
		context.runOnClient(client -> client.gui.setScreen(null));
		context.waitFor(client -> "fossil_dye".equals(showing()));
		clear(context);
		tell(world, "\"WOW! Alex found a Mythological Dye!\"");
		tell(world, "\"Alex: RARE DROP! Warden Heart\"");
		context.waitTicks(10);
		check(read(context, RngsClientGameTest::showing) == null, "drops of other players must be ignored");
		check(has(HIDDEN, "found a Celeste Dye") && has(HIDDEN, "found a Holly Dye"), "own dyes are hidden");
		check(has(SHOWN, "Alex found a Mythological Dye") && has(SHOWN, "Alex: RARE DROP!"), "messages about other players stay");
		tell(world, "\"RARE DROP! Revenant Viscera\"");
		tell(world, "\"RARE DROP! Something Brand New\"");
		context.waitTicks(10);
		check(has(HIDDEN, "Revenant Viscera") && has(SHOWN, "Something Brand New"), "only known drops are hidden");
		HIDDEN.clear();
		context.runOnClient(client -> Config.get().settings.set(Settings.CHAT, "Show all"));
		tell(world, "\"RARE DROP! Revenant Viscera\"");
		context.waitTicks(10);
		check(has(SHOWN, "Revenant Viscera") && !has(HIDDEN, "Revenant Viscera"), "messages can be shown again");
		context.runOnClient(client -> Config.get().settings.unset(Settings.CHAT));

		tell(world, "\"RARE DROP! Enchanted Book (+208% Magic Find)\"");
		world.getServer().runCommand("give @a minecraft:enchanted_book[minecraft:custom_data={id:\"ENCHANTED_BOOK\",enchantments:{ultimate_chimera:1}}]");
		context.waitFor(client -> "chimera_1".equals(showing()));
		clear(context);
		context.waitTicks(80);
		check(read(context, History.INSTANCE::totalDrops) == before + 6, "six real drops should be counted, not " + (read(context, History.INSTANCE::totalDrops) - before));
		context.runOnClient(client -> Config.get().settings.unset(Settings.ONLY_SKYBLOCK));
	}

	/** The High Class Archfiend Helmet, with a helmet that has its SkyBlock ID and the messages that players see. */
	private static void helmet(ClientGameTestContext context, TestSingleplayerContext world) {
		String jackpot = "[{text:\"JACKPOT! \",color:\"green\",bold:true},{text:\"You just \",color:\"yellow\",bold:false},{text:\"DOUBLED \",color:\"green\"},"
				+ "{text:\"a \",color:\"yellow\",bold:false},{text:\"%s\",color:\"light_purple\",bold:false},{text:\"!\",color:\"yellow\",bold:false}]";
		String womp = jackpot.replace("JACKPOT", "WOMP WOMP").replace("DOUBLED", "DELETED").replace("green", "red");
		String heart = "\"INSANE DROP!  (Warden Heart) (+300%% Magic Find)\"".replace("%%", "%");
		String me = context.computeOnClient(client -> client.getUser().getName());
		HIDDEN.clear();
		SHOWN.clear();
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		shot(context, "srng test doubled chimera", "helmet-doubled-test", 1500);
		shot(context, "srng test deleted warden_heart", "helmet-deleted-test", 600, 1500);
		check(!read(context, Helmet.INSTANCE::worn), "no helmet yet");
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		RngsScreen menu = openMenu(context);
		context.runOnClient(client -> menu.open("General"));
		context.waitTicks(4);
		point(context, "section " + Settings.HELMET_SECTION);
		context.takeScreenshot("helmet-setting-off");
		server(world, "item replace entity @a armor.head with minecraft:player_head[minecraft:custom_data={id:\"HIGH_CLASS_ARCHFIEND_HELMET\"}]");
		context.waitFor(client -> Helmet.INSTANCE.worn());
		context.waitTicks(2);
		context.takeScreenshot("helmet-setting-worn");
		context.runOnClient(client -> client.gui.setScreen(null));
		context.getInput().resizeWindow(1280, 720);
		context.waitTicks(3);

		// Without a book in the message or the inventory, the helmet still tells which one it is.
		int before = read(context, History.INSTANCE::totalDrops);
		tell(world, "\"RARE DROP! Enchanted Book (+208% Magic Find)\"");
		tell(world, jackpot.replace("%s", "Chimera I"));
		context.waitFor(client -> "chimera_1".equals(showing()));
		check(read(context, () -> QUEUE.current().drop.quantity()) == 2, "a doubled Chimera is two");
		context.runOnClient(client -> QUEUE.current().seek(1500));
		context.takeScreenshot("helmet-doubled");
		clear(context);

		tell(world, "\"  VANGUARD CORPSE LOOT! \"");
		tell(world, "\"    Shattered Locket x2\"");
		tell(world, jackpot.replace("%s", "Shattered Locket x2"));
		context.waitFor(client -> "shattered_locket".equals(showing()));
		check(read(context, () -> QUEUE.current().drop.quantity()) == 4, "two doubled lockets are four");
		context.runOnClient(client -> QUEUE.current().seek(1500));
		context.takeScreenshot("helmet-four");
		clear(context);
		check(read(context, History.INSTANCE::totalDrops) == before + 2, "both are in the history");
		check(has(HIDDEN, "JACKPOT! You just DOUBLED a Chimera I"), "the message of a doubled drop is hidden with the drop message");

		// Deleted drops show nothing until the player wants to see them.
		tell(world, heart);
		tell(world, womp.replace("%s", "Warden Heart"));
		context.waitTicks(40);
		check(read(context, RngsClientGameTest::showing) == null, "a deleted drop is not shown as one");
		check(has(SHOWN, "WOMP WOMP! You just DELETED a Warden Heart"), "its message stays");
		context.runOnClient(client -> Config.get().settings.set(Settings.HELMET_DELETED, true));
		tell(world, "\"WOW! " + me + " found a Frostbitten Dye!\\nAn unbelievable 1/50,000 chance!\\nTragically, this item was DELETED by their High Class Archfiend Helmet!\"");
		tell(world, womp.replace("%s", "Frostbitten Dye"));
		context.waitFor(client -> "frostbitten_dye".equals(showing()));
		check(read(context, () -> QUEUE.current().drop.deleted()), "it says that it was deleted");
		context.runOnClient(client -> QUEUE.current().seek(1500));
		context.takeScreenshot("helmet-deleted");
		clear(context);
		context.waitTicks(40);
		check(read(context, RngsClientGameTest::showing) == null, "two messages about one dye are one drop");
		check(read(context, History.INSTANCE::totalDrops) == before + 2, "deleted drops are not in the history");

		// A drop that the helmet does not touch.
		tell(world, heart);
		context.waitTicks(4);
		check(read(context, RngsClientGameTest::showing) == null, "it waits for the helmet");
		context.waitFor(client -> "warden_heart".equals(showing()));
		check(read(context, () -> QUEUE.current().drop.quantity()) == 1, "and then plays as usual");
		clear(context);
		server(world, "item replace entity @a armor.head with minecraft:air");
		context.waitFor(client -> !Helmet.INSTANCE.worn());
		context.runOnClient(client -> {
			Config.get().settings.unset(Settings.HELMET_DELETED);
			Config.get().settings.unset(Settings.ONLY_SKYBLOCK);
		});
	}

	/** Diamond trophies play like every other drop. The other tiers do nothing. */
	private static void trophies(ClientGameTestContext context, TestSingleplayerContext world) {
		// The helmet still counts for a moment after it was taken off.
		context.waitTicks(45);
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		int before = read(context, History.INSTANCE::totalDrops);
		String fish = "[{text:\"\uE02A \",color:\"gold\"},{text:\"TROPHY %s! \",color:\"gold\",bold:true},{text:\"You caught \",color:\"white\",bold:false},"
				+ "{text:\"%s \",color:\"%s\",bold:false},{text:\"%s\",color:\"%s\",bold:true},{text:\"!\",color:\"white\",bold:false}]";
		tell(world, String.format(fish, "FISH", "Lavahorse", "blue", "GOLD", "gold"));
		tell(world, String.format(fish, "FROG", "Tree Frog", "dark_purple", "SILVER", "gray"));
		tell(world, "\"NEW DISCOVERY: Mana Ray DIAMOND\"");
		context.waitTicks(15);
		check(read(context, RngsClientGameTest::showing) == null, "only diamond trophies play the animation");

		for (String[] one : new String[][] {{"FISH", "Lavahorse", "blue", "lavahorse_diamond"}, {"FISH", "Golden Fish", "gold", "golden_fish_diamond"},
				{"FROG", "Tree Frog", "dark_purple", "tree_frog_diamond"}}) {
			long start = System.nanoTime();
			tell(world, String.format(fish, one[0], one[1], one[2], "DIAMOND", "aqua"));
			context.waitFor(client -> one[3].equals(showing()));
			System.out.println("[speed] " + one[1] + ": " + (System.nanoTime() - start) / 1_000_000 + " ms from the message to the animation");
			context.runOnClient(client -> QUEUE.current().seek(1500));
			context.takeScreenshot("trophy-" + one[3]);
			clear(context);
		}

		check(read(context, History.INSTANCE::totalDrops) == before + 3, "three catches are three drops");
		context.runOnClient(client -> Config.get().settings.unset(Settings.ONLY_SKYBLOCK));
	}

	/** With 36 full slots nothing arrives in the inventory, so everything has to come from the message. */
	private static void fullInventory(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));

		for (int slot = 0; slot < 36; slot++) {
			server(world, "item replace entity @a container." + slot + " with minecraft:bedrock 64");
		}

		context.waitFor(client -> client.player.getInventory().getFreeSlot() < 0);
		long start = System.nanoTime();
		tell(world, "\"INSANE DROP!  (Warden Heart) (+300% Magic Find)\"");
		context.waitFor(client -> "warden_heart".equals(showing()));
		System.out.println("[speed] full inventory: " + (System.nanoTime() - start) / 1_000_000 + " ms");
		clear(context);

		// The message does not say which book, but the mob drops no other.
		server(world, "execute at @p run summon minecraft:pig ~2 ~ ~ {Tags:[\"mob\"],NoAI:1b,NoGravity:1b}",
				"execute at @p run summon minecraft:armor_stand ~2 ~1.2 ~ {Tags:[\"mob\"],Marker:1b,Invisible:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"[Lv750] Empyrean Minos Inquisitor 1M/1M\u2764\"}");
		context.waitTicks(15);
		server(world, "kill @e[tag=mob]");
		start = System.nanoTime();
		tell(world, "\"RARE DROP! Enchanted Book (+208% Magic Find)\"");
		context.waitFor(client -> "chimera_1".equals(showing()));
		System.out.println("[speed] book with a full inventory: " + (System.nanoTime() - start) / 1_000_000 + " ms");
		clear(context);
		server(world, "clear @a");
		context.waitTicks(3);
		context.runOnClient(client -> Config.get().settings.unset(Settings.ONLY_SKYBLOCK));
	}

	private static String hold(String id, String model, String... lore) {
		return "item replace entity @a weapon.mainhand with minecraft:" + model + "[minecraft:custom_data={id:\"" + id + "\"},minecraft:item_name=\"" + id + "\",minecraft:lore=[\""
				+ String.join("\",\"", lore) + "\"]]";
	}

	private static List<com.brolikefrfr.skyblockrngs.client.misc.Cooldowns.Row> cooldowns() {
		return com.brolikefrfr.skyblockrngs.client.misc.MiscHud.COOLDOWNS.rows(net.minecraft.util.Util.getMillis(), true, true);
	}

	/** The cooldown of the held item and the Strength of Ragnarock, with real clicks and the messages of the game. */
	private static void misc(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		context.getInput().lookAt(0, -70);
		server(world, "execute as @a at @s run tp @s ~ ~ ~ 0 -70", hold("GIANTS_SWORD", "wooden_sword", "Damage: +500", "Ability: Giant's Slam  RIGHT CLICK", "Slam your sword into", "Mana Cost: 100", "Cooldown: 30s"));
		context.waitFor(client -> cooldowns().size() == 1);
		check(read(context, () -> cooldowns().getFirst().left()) == 0, "it starts ready");
		context.waitTicks(3);
		context.takeScreenshot("cooldown-ready");
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		check(read(context, () -> cooldowns().getFirst().left()) == 0, "a left click is not its ability");
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		context.waitTicks(3);
		long left = read(context, () -> cooldowns().getFirst().left());
		check(left > 28_000 && left <= 30_000, "the right click starts 30 seconds, not " + left);
		context.takeScreenshot("cooldown-running");

		// Two abilities, and the sword keeps counting.
		server(world, hold("GYROKINETIC_WAND", "wooden_hoe", "Ability: Gravity Storm  LEFT CLICK", "Mana Cost: 1,200", "Cooldown: 30s", "", "Ability: Cells Alignment  RIGHT CLICK", "Mana Cost: 220", "Cooldown: 10s"));
		context.waitFor(client -> cooldowns().size() == 3);
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		check(read(context, () -> cooldowns().get(0).left()) > 28_000 && read(context, () -> cooldowns().get(1).left()) == 0, "every click has its own cooldown");
		context.takeScreenshot("cooldown-three");
		server(world, "title @a actionbar \"NOT ENOUGH MANA\"");
		context.waitFor(client -> cooldowns().get(0).left() == 0);

		server(world, hold("RAGNAROCK_AXE", "wooden_axe", "Damage: +200", "Strength: +250", "", "Ability: Ragnarock RIGHT CLICK", "Begin a channel.", "After not taking damage for 3s, gain 1.5x this", "weapon's Strength for 10s.",
				"Mana Cost: 500", "Cooldown: 20s"));
		context.waitFor(client -> cooldowns().getFirst().name().equals("Ragnarock"));
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		context.waitTicks(2);
		overlay(world, "\u00A7c1,500/1,500\u2764     \u00A7b-500 Mana (\u00A76Ragnarock\u00A7b)     \u00A7a\u00A7lCASTING IN 3s");
		context.waitTicks(10);
		context.takeScreenshot("ragnarock-casting");
		var axe = com.brolikefrfr.skyblockrngs.client.misc.MiscHud.RAGNAROCK;
		check(read(context, () -> axe.left(net.minecraft.util.Util.getMillis())) == 0, "no Strength before it is cast");
		overlay(world, "\u00A7a\u00A7lCASTING");
		context.waitFor(client -> axe.left(net.minecraft.util.Util.getMillis()) > 0);
		check(read(context, axe::gained).equals("+375 Strength"), "1.5 times the 250 of the weapon, not " + read(context, axe::gained));
		context.waitTicks(3);
		context.takeScreenshot("ragnarock-strength");
		server(world, hold("GIANTS_SWORD", "wooden_sword", "Ability: Giant's Slam  RIGHT CLICK", "Mana Cost: 100", "Cooldown: 30s"));
		context.waitFor(client -> cooldowns().getFirst().name().equals("Giant's Slam"));
		check(read(context, () -> axe.left(net.minecraft.util.Util.getMillis())) > 0, "the Strength stays after switching items");
		context.runOnClient(client -> Config.get().settings.set(Settings.COOLDOWN, false).set(Settings.RAGNAROCK, false));
		context.waitTicks(3);
		context.takeScreenshot("misc-off");
		context.runOnClient(client -> {
			Config.get().settings.unset(Settings.COOLDOWN);
			Config.get().settings.unset(Settings.RAGNAROCK);
			Config.get().settings.unset(Settings.ONLY_SKYBLOCK);
		});
		server(world, "clear @a");
		context.waitTicks(3);
	}

	private static void overlay(TestSingleplayerContext world, String text) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().sendSystemMessage(net.minecraft.network.chat.Component.literal(text), true));
	}

	/** The same item in several categories, the parts of a category, and deleting drops from the history. */
	private static void sections(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		RngsScreen menu = openMenu(context);
		context.runOnClient(client -> menu.open("Items"));
		context.waitTicks(3);
		choose(context, "Item category", "Mythological Ritual");
		context.waitFor(client -> menu.locate("Chances of Mythological Dye") != null, 40);
		context.takeScreenshot("sections-diana");
		choose(context, "Item category", "Dyes");
		choose(context, "Item sub category", "Mythological Ritual");
		context.waitFor(client -> menu.locate("Chances of Mythological Dye") != null, 40);
		check(read(context, () -> menu.locate("Chances of Celeste Dye")) == null, "only this part is listed");
		context.takeScreenshot("sections-dyes");
		choose(context, "Item category", "Fishing");
		click(context, "Item sub category");
		context.waitTicks(2);
		context.takeScreenshot("sections-fishing-list");
		click(context, "choice Lava fishing");
		context.waitFor(client -> menu.locate("Chances of Burnt Texts") != null, 40);
		context.takeScreenshot("sections-fishing-lava");
		choose(context, "Item sub category", "Trophy frogs");
		context.waitFor(client -> menu.locate("Chances of Common Frog DIAMOND") != null, 40);
		context.takeScreenshot("sections-fishing-frogs");
		choose(context, "Item category", "All categories");

		context.runOnClient(client -> menu.open("Drop History"));
		context.waitTicks(3);
		context.takeScreenshot("history");
		int before = read(context, History.INSTANCE::totalDrops);
		choose(context, "History category", "Fishing");
		choose(context, "History sub category", "Trophy frogs");
		context.takeScreenshot("history-frogs");
		check(read(context, () -> menu.locate("Delete this Lavahorse DIAMOND")) == null, "a fish is not a frog");
		click(context, "Delete this Tree Frog DIAMOND");
		context.waitTicks(3);
		context.takeScreenshot("history-delete");
		check(read(context, History.INSTANCE::totalDrops) == before, "it asks first");
		click(context, "Delete");
		check(read(context, History.INSTANCE::totalDrops) == before - 1, "one drop is gone");
		choose(context, "History category", "All categories");
		click(context, "Select this Lavahorse DIAMOND");
		click(context, "Select this Golden Fish DIAMOND");
		context.waitTicks(2);
		context.takeScreenshot("history-selected");
		click(context, "Delete selected");
		click(context, "Delete");
		check(read(context, History.INSTANCE::totalDrops) == before - 3, "two more are gone");
		check(read(context, () -> History.INSTANCE.newest().stream().noneMatch(e -> e.name().contains("DIAMOND"))), "the right ones are gone");
		context.runOnClient(client -> client.gui.setScreen(null));
		context.getInput().resizeWindow(1280, 720);
		context.waitTicks(3);
	}

	private static void choose(ClientGameTestContext context, String list, String choice) {
		click(context, list);
		click(context, "choice " + choice);
	}

	private static void server(TestSingleplayerContext world, String... commands) {
		for (String line : commands) {
			world.getServer().runCommand(line);
		}
	}

	/** The chance on the reveal depends on the mob that died, with its name above it like in SkyBlock. */
	private static void mobs(ClientGameTestContext context, TestSingleplayerContext world) {
		String me = context.computeOnClient(client -> client.getUser().getName());
		String mob = "execute at @p run summon minecraft:pig ~2 ~ ~ {Tags:[\"mob\"],NoAI:1b,NoGravity:1b}";
		String tag = "execute at @p run summon minecraft:armor_stand ~2 ~%s ~ {Tags:[\"mob\"],Marker:1b,Invisible:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:\"%s\"}";
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		// The tier is read from the quest in the sidebar.
		server(world, "scoreboard objectives add side dummy \"SKYBLOCK\"", "scoreboard objectives setdisplay sidebar side", "scoreboard players set line side 1",
				"scoreboard players display name line side \"Sven Packmaster III\"");

		for (String owner : List.of("Alex", me)) {
			server(world, mob, String.format(java.util.Locale.ROOT, tag, "1.2", "☠ Sven Packmaster 750k❤"), String.format(java.util.Locale.ROOT, tag, "0.9", "Spawned by: " + owner));
			context.waitTicks(15);
			server(world, "kill @e[tag=mob]");
			context.waitTicks(10);
			check(read(context, RngsClientGameTest::showing) == null, "a dying mob never plays an animation by itself");
			tell(world, "\"WOW! " + me + " found a Celeste Dye!\"");
			context.waitFor(client -> "celeste_dye".equals(showing()));
			double chance = read(context, () -> QUEUE.current().drop.chance());
			check(Math.abs(chance - (owner.equals(me) ? 0.0002 : 0.001)) < 1e-9, "the chance of the player's own boss, not " + chance);
			context.runOnClient(client -> QUEUE.current().seek(1500));
			context.takeScreenshot("chance-" + (owner.equals(me) ? "own" : "other"));
			clear(context);
		}

		server(world, "scoreboard objectives remove side");
		context.runOnClient(client -> Config.get().settings.unset(Settings.ONLY_SKYBLOCK));
	}

	/** The same dye from a common and a rare mythological mob, a Runic mob, and the message with the chance. */
	private static void tiers(ClientGameTestContext context, TestSingleplayerContext world) {
		String me = context.computeOnClient(client -> client.getUser().getName());
		String mob = "execute at @p run summon minecraft:pig ~2 ~ ~ {Tags:[\"mob\"],NoAI:1b,NoGravity:1b}";
		String tag = "execute at @p run summon minecraft:armor_stand ~2 ~1.2 ~ {Tags:[\"mob\"],Marker:1b,Invisible:1b,NoGravity:1b,CustomNameVisible:1b,CustomName:%s}";
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		// The kills follow each other, so an earlier and better mob must not win.
		String[][] kills = {
				{"\"[Lv750] Empyrean King Minos 1M/1M\u2764\"", "Mythological Dye", "0.01", "rare"},
				{"\"[Lv50] Blessed Minos Hunter 1M/1M\u2764\"", "Mythological Dye", "0.0001", "common"},
				{"\"[Lv750] Empyrean Manticore 1M/1M\u2764\"", "Mythological Dye", "0.01", "manticore"},
				{"[{text:\"[Lv120] \",color:\"gray\"},{text:\"Zombie \",color:\"dark_purple\"},{text:\"10/10\u2764\",color:\"green\"}]", "Periwinkle Dye", "0.001", "runic"}};

		for (String[] kill : kills) {
			context.waitTicks(35);
			server(world, mob, String.format(java.util.Locale.ROOT, tag, kill[0]));
			context.waitTicks(15);
			// The message comes first, and the death right after it.
			tell(world, "\"WOW! " + me + " found a " + kill[1] + "!\"");
			server(world, "kill @e[tag=mob]");
			context.waitFor(client -> QUEUE.current() != null);
			double chance = read(context, () -> QUEUE.current().drop.chance());
			check(Math.abs(chance - Double.parseDouble(kill[2])) < 1e-9, kill[1] + " from " + kill[0] + " has " + chance);
			context.runOnClient(client -> QUEUE.current().seek(1500));
			context.takeScreenshot("tier-" + kill[3]);
			clear(context);
		}

		context.waitTicks(110);
		HIDDEN.clear();
		tell(world, "\"WOW! " + me + " found a Mythological Dye!\"");
		tell(world, "\"An unbelievable 1/50,000 (0.002%) chance! (+300 Magic Find)\"");
		context.waitFor(client -> "mythological_dye".equals(showing()));
		check(Math.abs(read(context, () -> QUEUE.current().drop.chance()) - 0.008) < 1e-9, "the stated chance with Magic Find, not " + read(context, () -> QUEUE.current().drop.chance()));
		check(has(HIDDEN, "An unbelievable 1/50,000"), "both lines are hidden");
		context.runOnClient(client -> QUEUE.current().seek(1500));
		context.takeScreenshot("tier-stated");
		clear(context);
		check(read(context, () -> Calculator.get().of(Registry.find("mythological_dye")).magicFind) == 300, "a real drop fills in its Magic Find");
		check(read(context, () -> Calculator.get().of(Registry.find("warden_heart")).magicFind) == 300, "also for other items");
		check(read(context, () -> Calculator.get().of(Registry.find("periwinkle_dye")).magicFind) == 0, "nothing carries over to another dye");
		context.runOnClient(client -> Config.get().settings.unset(Settings.ONLY_SKYBLOCK));
	}

	/** Clicking an item shows its sources, and the calculator changes their chances. */
	private static void chances(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		RngsScreen menu = openMenu(context);
		context.runOnClient(client -> menu.open("Items"));
		context.waitTicks(3);
		click(context, "Find an item");
		context.getInput().typeChars("mythological");
		context.waitTicks(3);
		click(context, "Chances of Mythological Dye");
		check(read(context, () -> menu.scope().item()) == Registry.find("mythological_dye"), "clicking an item opens it");
		context.waitTicks(3);
		context.takeScreenshot("chances-from-drop");
		click(context, "Magic Find");
		context.getInput().typeChars("300");
		context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
		context.waitTicks(2);
		click(context, "Bucket of Dye");
		click(context, "Four-leaf Clover");
		click(context, "x2");
		click(context, "Miracle Chance level");
		context.getInput().typeChars("10");
		context.getInput().pressKey(GLFW.GLFW_KEY_ENTER);
		context.waitTicks(3);
		double real = read(context, () -> Calculator.get().chance(Registry.find("mythological_dye"), Sources.of(Registry.find("mythological_dye")).getFirst()));
		check(Math.abs(real - 0.01 * 4 * 1.06 * 2) < 1e-9, "the calculator uses what was typed, not " + real);
		context.takeScreenshot("chances-calculated");
		check(java.nio.file.Files.exists(read(context, () -> Config.get().folder.resolve("calculator.json"))), "the numbers are remembered");
		context.runOnClient(client -> menu.preview.seekTo(0.6f));
		context.waitTicks(3);
		context.takeScreenshot("chances-preview");
		// Another dye has the same dye chance items, but none of the other numbers.
		context.runOnClient(client -> menu.edit(new Scope(null, Registry.find("aquamarine_dye")), "Items"));
		context.waitTicks(3);
		click(context, "Drop chances");
		context.waitTicks(3);
		context.runOnClient(client -> menu.preview.seekTo(0.6f));
		context.waitTicks(3);
		context.takeScreenshot("chances-other-dye");
		double other = read(context, () -> Calculator.test(Registry.find("aquamarine_dye")).chance());
		check(Math.abs(other - 0.004 * 1.06) < 1e-9, "only the dye chance items count for another dye, not " + other);
		context.runOnClient(client -> menu.edit(new Scope(null, Registry.find("mythological_dye")), "Items"));
		context.waitTicks(3);
		click(context, "Item settings");
		context.waitTicks(3);
		context.takeScreenshot("chances-settings");
		click(context, "Drop chances");
		context.waitTicks(3);
		click(context, "< All items");
		check(read(context, () -> menu.scope().item()) == null, "back to the list");

		context.runOnClient(client -> client.gui.setScreen(null));
		command(context, "srng test mythological_dye");
		context.waitFor(client -> "mythological_dye".equals(showing()));
		check(Math.abs(read(context, () -> QUEUE.current().drop.chance()) - real) < 1e-9, "the test command uses the numbers of the item");
		context.runOnClient(client -> QUEUE.current().seek(1500));
		context.takeScreenshot("chances-command");
		clear(context);
		RngsScreen pages = openMenu(context);
		for (String id : List.of("necrons_handle", "aquamarine_dye", "bone_dye", "chimera_1", "common_scatha", "wild_strawberry_dye", "pure_blue_dye", "legendary_ender_dragon")) {
			context.runOnClient(client -> pages.edit(new Scope(null, Registry.find(id)), "Items"));
			context.waitTicks(3);
			click(context, "Drop chances");
			context.waitTicks(3);
			context.takeScreenshot("chances-" + id);
		}

		context.runOnClient(client -> {
			pages.edit(Scope.GLOBAL, "Items");
			client.gui.setScreen(null);
		});
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(3);
		RngsScreen small = openMenu(context);
		context.runOnClient(client -> small.edit(new Scope(null, Registry.find("mythological_dye")), "Items"));
		context.waitTicks(3);
		click(context, "Drop chances");
		context.waitTicks(3);
		context.takeScreenshot("chances-small");
		context.runOnClient(client -> client.gui.setScreen(null));
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(2);
	}

	/** The player's own files must reach a sound channel and stay there, not only be accepted. */
	private static void customSounds(ClientGameTestContext context) {
		List<SoundInstance> played = new CopyOnWriteArrayList<>();
		SoundEventListener listener = (sound, events, range) -> played.add(sound);
		context.runOnClient(client -> {
			Path folder = Config.get().folder.resolve("sounds");

			try (InputStream in = client.getResourceManager().open(Identifier.withDefaultNamespace("sounds/ui/toast/challenge_complete.ogg"))) {
				Files.createDirectories(folder);
				Files.copy(in, folder.resolve("own-sound.ogg"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}

			Sounds.refresh();
			client.getSoundManager().addListener(listener);
		});
		List<String> sounds = read(context, Sounds::custom);
		check(sounds.contains("custom:own-sound.ogg"), "the file is found");

		for (String id : sounds) {
			played.clear();
			context.runOnClient(client -> Config.get().style.set(StyleOptions.SOUND_ID, id).set(StyleOptions.SOUND_VOLUME, 2));
			command(context, "srng test celeste_dye");
			context.waitFor(client -> showing() != null);
			context.waitTicks(30);
			SoundInstance sound = played.stream().filter(s -> s.getIdentifier().getNamespace().equals("skyblockrngs")).findFirst().orElse(null);
			check(sound != null, id + " was not played");
			check(context.computeOnClient(client -> client.getSoundManager().isActive(sound)), id + " stopped at once");
			clear(context);
		}

		context.runOnClient(client -> {
			client.getSoundManager().removeListener(listener);
			Config.get().style.unset(StyleOptions.SOUND_ID);
			Config.get().style.unset(StyleOptions.SOUND_VOLUME);
		});
	}

	/** Measures the work on the game thread. The graphics card is not included. */
	private static void performance(ClientGameTestContext context) {
		context.runOnClient(client -> {
			for (String preset : List.of("Classic", "Mythic")) {
				Playback playback = new Playback(Drop.test(Registry.find("warden_heart")), Presets.values(preset).flatten(), 1);
				long best = Long.MAX_VALUE;

				for (int round = 0; round < 8; round++) {
					long start = System.nanoTime();

					for (int i = 0; i < 500; i++) {
						playback.seek(1 + (playback.motion.duration() - 2) * i / 500);
						playback.draw(new GuiGraphicsExtractor(client, new GuiRenderState(), 0, 0), 0, 0, client.getWindow().getGuiScaledWidth(),
								client.getWindow().getGuiScaledHeight());
					}

					best = Math.min(best, (System.nanoTime() - start) / 500);
				}

				System.out.println("[perf] " + preset + ": " + best / 1000 + " microseconds per frame");
				check(best < 2_000_000, "a frame should take far less than 2 ms");
			}
		});
	}

	/** The big lists. The game compares every new shape with all others, so many small ones get slow quickly. */
	private static void listSpeed(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);

		for (var screen : java.util.Map.<String, Supplier<net.minecraft.client.gui.screens.Screen>>of("Checklist", () -> new ChecklistScreen(null, false),
				"Unique checklist", () -> new ChecklistScreen(null, true), "Item list", () -> new ItemListScreen(null)).entrySet()) {
			context.runOnClient(client -> client.gui.setScreen(screen.getValue().get()));
			context.waitTicks(3);
			context.runOnClient(client -> {
				long best = Long.MAX_VALUE;

				for (int round = 0; round < 10; round++) {
					long start = System.nanoTime();

					for (int i = 0; i < 20; i++) {
						client.gui.screen().extractRenderState(new GuiGraphicsExtractor(client, new GuiRenderState(), 0, 0), 0, 0, 0);
					}

					best = Math.min(best, (System.nanoTime() - start) / 20);
				}

				System.out.println("[perf] " + screen.getKey() + ": " + best / 1000 + " microseconds per frame");
				check(best < 5_000_000, screen.getKey() + " should take far less than 5 ms");
				client.gui.setScreen(null);
			});
			context.waitForScreen(null);
		}

		context.getInput().resizeWindow(1280, 720);
	}

	private static ItemListScreen openList(ClientGameTestContext context) {
		command(context, "srng items");
		context.waitForScreen(ItemListScreen.class);
		context.waitTicks(4);
		return context.computeOnClient(client -> (ItemListScreen) client.gui.screen());
	}

	private static void itemList(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		ItemListScreen list = openList(context);
		context.takeScreenshot("list");
		click(context, "Find an item");
		context.getInput().typeChars("ender dragon");
		context.waitTicks(3);
		click(context, "play legendary_ender_dragon");
		context.waitFor(client -> list.playing() != null && list.playing().drop.key().equals("legendary_ender_dragon"));
		context.runOnClient(client -> list.playing().seek(1500));
		context.takeScreenshot("list-playing");
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTicks(2);
		check(read(context, list::playing) == null, "Escape should end the reveal");
		context.runOnClient(client -> client.gui.setScreen(null));
		context.waitForScreen(null);
	}

	/** Both checklists with real clicks, a real drop, and the small screen that leads to them. */
	private static void checklists(ClientGameTestContext context, TestSingleplayerContext world) {
		RngItem heart = Registry.find("warden_heart");
		RngItem dye = Registry.find("celeste_dye");
		int before = read(context, () -> Checklist.INSTANCE.count(heart));
		check(before > 0, "the drops from before are counted");
		command(context, "srng test warden_heart");
		context.waitFor(client -> QUEUE.current() != null);
		clear(context);
		check(read(context, () -> Checklist.INSTANCE.count(heart)) == before, "previews are not counted");
		context.getInput().resizeWindow(1920, 1080);
		command(context, "srng checklist");
		context.waitForScreen(ChecklistScreen.class);
		context.waitTicks(4);
		check(context.computeOnClient(client -> !((ChecklistScreen) client.gui.screen()).unique()), "the one with numbers");
		context.takeScreenshot("checklist");
		choose(context, "Checklist category", "Dyes");
		check(context.computeOnClient(client -> locate(client.gui.screen(), "count warden_heart") == null && locate(client.gui.screen(), "count celeste_dye") != null), "only dyes");
		choose(context, "Checklist sub category", "Mythological Ritual");
		context.takeScreenshot("checklist-dyes");
		choose(context, "Checklist category", "All categories");
		click(context, "Find an item");
		context.getInput().typeChars("warden");
		context.waitTicks(3);
		context.takeScreenshot("checklist-search");
		check(context.computeOnClient(client -> locate(client.gui.screen(), "count warden_heart") != null && locate(client.gui.screen(), "count celeste_dye") == null), "the search works");
		context.runOnClient(client -> client.gui.setScreen(null));

		// Both follow the style of the menu.
		for (String style : com.brolikefrfr.skyblockrngs.client.gui.Theme.STYLES) {
			for (boolean unique : new boolean[] {false, true}) {
				context.runOnClient(client -> {
					Config.get().settings.set(Settings.UI_STYLE, style);
					client.gui.setScreen(new ChecklistScreen(null, unique));
				});
				context.waitTicks(4);
				context.takeScreenshot("checklist-" + style.toLowerCase(java.util.Locale.ROOT) + (unique ? "-unique" : ""));
			}
		}

		context.runOnClient(client -> {
			Config.get().settings.unset(Settings.UI_STYLE);
			client.gui.setScreen(null);
		});
		boolean had = read(context, () -> Checklist.INSTANCE.checked(dye));
		context.runOnClient(client -> Checklist.INSTANCE.automatic(false));
		command(context, "srng checklist unique");
		context.waitForScreen(ChecklistScreen.class);
		context.waitTicks(4);
		choose(context, "Checklist category", "Dyes");
		click(context, "check celeste_dye");
		check(read(context, () -> Checklist.INSTANCE.checked(dye)) != had, "a click changes the box");
		context.takeScreenshot("checklist-unique-dyes");
		click(context, "check celeste_dye");
		check(read(context, () -> Checklist.INSTANCE.checked(dye)) == had, "and back");
		choose(context, "Checklist category", "All categories");
		click(context, "Check automatically");
		check(read(context, () -> Checklist.INSTANCE.automatic() && Checklist.INSTANCE.checked(heart)), "earlier drops are checked");
		context.waitTicks(10);
		context.takeScreenshot("checklist-unique");

		// A real drop while the list is open.
		context.runOnClient(client -> {
			Checklist.INSTANCE.toggle(heart);
			Config.get().settings.set(Settings.ONLY_SKYBLOCK, false);
		});
		tell(world, "\"RARE DROP! Warden Heart\"");
		context.waitFor(client -> Checklist.INSTANCE.checked(heart) && Checklist.INSTANCE.count(heart) == before + 1, 60);
		context.runOnClient(client -> {
			Config.get().settings.unset(Settings.ONLY_SKYBLOCK);
			Checklist.INSTANCE.automatic(false);
			client.gui.setScreen(null);
		});
		clear(context);

		for (String name : List.of("snrg", "srng")) {
			command(context, name + " checklists");
			context.waitForScreen(ChecklistMenuScreen.class);
			context.waitTicks(4);
			context.takeScreenshot("checklists");
			boolean unique = name.equals("srng");
			point(context, unique ? "Unique checklist" : "Checklist");
			context.waitTicks(8);
			context.takeScreenshot("checklists-hover");
			click(context, unique ? "Unique checklist" : "Checklist");
			context.waitForScreen(ChecklistScreen.class);
			check(context.computeOnClient(client -> ((ChecklistScreen) client.gui.screen()).unique()) == unique, "each button opens its own list");
			context.waitTicks(3);
			click(context, "Close");
			context.waitForScreen(ChecklistMenuScreen.class);
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			context.waitForScreen(null);
		}
	}

	private static net.minecraft.world.item.ItemStack accessory(String id, String rarity, boolean raised) {
		var known = Accessory.byId(id);
		var listed = Registry.bySkyblockId(id);
		var stack = (listed != null ? ItemStacks.of(listed) : ItemStacks.named(known.name())).copy();
		var data = new net.minecraft.nbt.CompoundTag();
		data.putString("id", id);

		if (raised) {
			data.putInt("rarity_upgrades", 1);
		}

		stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(data));
		String line = raised ? "\u00A7ka\u00A7r " + rarity + " ACCESSORY \u00A7ka" : rarity + " ACCESSORY";
		stack.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
				net.minecraft.network.chat.Component.literal("\u00A77Something it does."), net.minecraft.network.chat.Component.literal(line))));
		return stack;
	}

	/** A slot of the bag for an accessory that the player does not have. */
	private static net.minecraft.world.item.ItemStack missing(String name) {
		var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:gray_dye"));
		var stack = new net.minecraft.world.item.ItemStack(item);
		stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("\u00A7c" + name));
		return stack;
	}

	/** Opens a menu that looks like the accessory bag, as the server does it. */
	private static void openBag(TestSingleplayerContext world, String title, List<net.minecraft.world.item.ItemStack> items) {
		world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			var chest = new net.minecraft.world.SimpleContainer(54);
			var glass = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:black_stained_glass_pane"));

			for (int slot = 0; slot < 54; slot++) {
				boolean edge = slot < 9 || slot >= 45 || slot % 9 == 0 || slot % 9 == 8;

				if (edge) {
					chest.setItem(slot, new net.minecraft.world.item.ItemStack(glass));
				}
			}

			for (int i = 0; i < items.size(); i++) {
				chest.setItem(10 + i / 7 * 9 + i % 7, items.get(i).copy());
			}

			player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, who) -> net.minecraft.world.inventory.ChestMenu.sixRows(id, inventory, chest),
					net.minecraft.network.chat.Component.literal(title)));
		});
	}

	/** Opens one page and waits until the panel next to it knows about it. */
	private static void turnTo(ClientGameTestContext context, TestSingleplayerContext world, int page, int pages, List<net.minecraft.world.item.ItemStack> items) {
		int before = read(context, AccessoryBag.INSTANCE::version);
		openBag(world, "(" + page + "/" + pages + ") Accessory Bag", items);
		context.waitFor(client -> AccessoryBag.INSTANCE.page() == page && AccessoryBag.INSTANCE.version() > before, 60);
		context.waitTicks(3);
	}

	/** Looks at a made-up accessory bag with three pages, and follows what the panel next to it and /srng mp say about it. */
	private static void magicalPower(ClientGameTestContext context, TestSingleplayerContext world) {
		AccessoryBag bag = AccessoryBag.INSTANCE;
		// Only written down, the test world does not know these commands.
		List<String> sent = new java.util.concurrent.CopyOnWriteArrayList<>();
		net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
			if (command.matches("(recipe|ahs|bz) .*")) {
				sent.add(command);
				return false;
			}

			return true;
		});
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		context.getInput().resizeWindow(1920, 1080);
		tell(world, "\"\\u00a7aYou are playing on profile: \\u00a7eTest" + System.currentTimeMillis() % 100000 + "\"");
		context.waitTicks(5);
		command(context, "srng mp");
		context.waitForScreen(MpScreen.class);
		context.waitTicks(4);
		context.takeScreenshot("mp-nothing-seen");
		click(context, "Close");
		context.waitForScreen(null);

		var one = read(context, () -> List.of(accessory("WOLF_TALISMAN", "UNCOMMON", false), accessory("REAPER_ORB", "LEGENDARY", false), accessory("HEGEMONY_ARTIFACT", "LEGENDARY", false),
				accessory("CANDY_RELIC", "MYTHIC", true), missing("Bits Talisman"), missing("Slayen't Ring")));
		var two = read(context, () -> List.of(accessory("TITANIUM_RING", "EPIC", true), accessory("RAZOR_SHARP_SHARK_TOOTH_NECKLACE", "LEGENDARY", false), accessory("SPEED_TALISMAN", "COMMON", false),
				missing("Master Skull - Tier 1"), missing("Bingo Talisman")));
		var three = read(context, () -> List.of(accessory("WOLF_RING", "RARE", false), accessory("BAT_ARTIFACT", "LEGENDARY", false), accessory("EXPERIENCE_ARTIFACT", "EPIC", false),
				missing("Skeleton Talisman"), missing("Zombie Talisman")));
		boolean prices = true;

		try {
			context.waitFor(client -> Prices.INSTANCE.price("RECOMBOBULATOR_3000") != null && Prices.INSTANCE.price("SLAYENT_RING") != null, 400);
		} catch (AssertionError e) {
			prices = false;
		}

		System.out.println("[mp] prices " + prices);

		// The panel follows the pages.
		turnTo(context, world, 1, 3, one);
		check(read(context, bag::toOpen).equals(List.of(2, 3)), "two pages are still unknown");
		check(read(context, bag::owned).size() == 4, "missing accessories and glass are not counted: " + read(context, bag::owned));
		check(context.computeOnClient(client -> com.brolikefrfr.skyblockrngs.client.gui.MpPanel.locate("best") != null), "the panel is next to the bag");
		context.takeScreenshot("mp-bag-1");
		turnTo(context, world, 2, 3, two);
		check(read(context, bag::toOpen).equals(List.of(3)), "one page is left");
		context.takeScreenshot("mp-bag-2");
		turnTo(context, world, 3, 3, three);
		check(read(context, bag::complete), "every page was read");
		// 8 + 16 + 2 x 16 + 22, 12 + 16 + 3, 16 + 12. The Wolf Talisman gives nothing next to its ring.
		check(read(context, () -> com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.power(bag.owned())) == 137, "all of it together");
		context.getInput().setCursorPos(5, 5);
		context.waitTicks(3);
		context.takeScreenshot("mp-bag-3");

		// Reading the same pages again changes nothing.
		int version = read(context, bag::version);
		openBag(world, "(1/3) Accessory Bag", one);
		context.waitTicks(12);
		openBag(world, "(3/3) Accessory Bag", three);
		context.waitTicks(12);
		check(read(context, bag::version) == version && read(context, bag::complete), "nothing is new");

		// Scrolling and clicking on the panel stays there, also with an item on the cursor.
		double[] slot = context.computeOnClient(client -> {
			int scale = client.getWindow().getGuiScale();
			var screen = client.gui.screen();
			return new double[] {((screen.width - 176) / 2 + 8 + 18 + 8) * scale, ((screen.height - 222) / 2 + 18 + 18 + 8) * scale};
		});
		context.getInput().setCursorPos(slot[0], slot[1]);
		context.waitTicks(2);
		context.takeScreenshot("mp-bag-tooltip");
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(4);
		check(context.computeOnClient(client -> !client.player.containerMenu.getCarried().isEmpty()), "an accessory is on the cursor");
		context.waitFor(client -> bag.owned().size() == 9, 40);
		point(context, "best");
		context.waitTicks(3);
		context.takeScreenshot("mp-bag-panel-tip");
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.getInput().scroll(-3);
		context.waitTicks(4);
		check(context.computeOnClient(client -> !client.player.containerMenu.getCarried().isEmpty()), "it was not thrown away");
		check(sent.isEmpty(), "nothing is sent with an item on the cursor, or by opening and turning pages: " + sent);
		context.getInput().setCursorPos(slot[0], slot[1]);
		context.waitTick();
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(4);
		check(read(context, () -> bag.owned().size() == 10), "it is back in the bag, and the panel knows: " + read(context, bag::owned).size());

		// One click is one command, and the bag stays open until the server opens something else.
		point(context, "best");
		var next = read(context, () -> com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.find(bag.owned(), Prices.INSTANCE::price, line -> true)).getFirst().best();
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(12);
		check(sent.equals(List.of("ahs " + next.name())), "left is the Auction House: " + sent);
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		context.waitTick();
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
		context.waitTicks(12);
		check(sent.size() == 2 && sent.get(1).equals(next.bazaar(Prices.INSTANCE::onBazaar)) && sent.get(1).startsWith("bz "), "right is the Bazaar, and a double click counts once: " + sent);
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
		context.waitTicks(12);
		check(sent.size() == 3 && sent.get(2).equals("recipe " + next.name()), "middle is the recipe: " + sent);
		check(read(context, () -> bag.owned().size() == 10), "nothing in the bag was touched");
		sent.clear();
		context.getInput().setCursorPos(5, 5);
		context.waitTick();

		for (String side : List.of("Right", "Off", "Left")) {
			context.runOnClient(client -> Config.get().settings.set(Settings.MP_SIDE, side));
			context.waitTicks(4);
			check(context.computeOnClient(client -> (com.brolikefrfr.skyblockrngs.client.gui.MpPanel.area() == null) == side.equals("Off")), "it is " + side);
			context.takeScreenshot("mp-bag-" + side.toLowerCase(java.util.Locale.ROOT));
		}

		for (int[] size : new int[][] {{1280, 720}, {854, 480}, {2560, 1080}}) {
			context.getInput().resizeWindow(size[0], size[1]);
			context.waitTicks(5);
			double[] at = context.computeOnClient(client -> com.brolikefrfr.skyblockrngs.client.gui.MpPanel.area());
			check(at != null && at[0] >= 0 && at[0] + at[2] <= context.computeOnClient(client -> (client.gui.screen().width - 176) / 2.0), "it fits next to the bag");
			context.takeScreenshot("mp-bag-" + size[0]);
		}

		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(4);
		check(context.computeOnClient(client -> com.brolikefrfr.skyblockrngs.client.gui.MpPanel.area() != null), "still there");
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitForScreen(null);
		context.waitTicks(15);
		check(context.computeOnClient(client -> client.gui.screen() == null), "nothing opens, because the panel said it already");

		// The big menu.
		command(context, "srng mp");
		context.waitForScreen(MpScreen.class);
		context.waitTicks(20);
		var found = context.computeOnClient(client -> ((MpScreen) client.gui.screen()).upgrades());
		System.out.println("[mp] " + found.size() + " upgrades, " + found.stream().filter(u -> u.best().coins() != null).count() + " with a price");
		found.stream().filter(u -> u.ways().size() > 1).limit(60).forEach(u -> System.out.println("[mp] " + u.best().name() + ": " + u.verdict() + " "
				+ u.ways().stream().map(w -> w.kind() + " " + w.coins() + " +" + w.gain()).toList()));
		check(found.size() > 100, "many ways are left");
		check(found.stream().noneMatch(u -> u.best().name().equals("Candy Relic")), "it cannot be recombobulated twice");
		check(found.stream().anyMatch(u -> u.best().name().equals("Hegemony Artifact") && u.best().gain() == 12), "it counts twice");
		context.takeScreenshot("mp-menu");
		check(sent.isEmpty(), "opening it sends nothing");
		// The Speed Ring is an upgrade with a recipe. Every click makes room for the menu that the server opens.
		for (int button : new int[] {GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_MOUSE_BUTTON_RIGHT, GLFW.GLFW_MOUSE_BUTTON_MIDDLE}) {
			if (context.computeOnClient(client -> client.gui.screen() == null)) {
				command(context, "srng mp");
				context.waitForScreen(MpScreen.class);
				context.waitTicks(4);
			}

			click(context, "Upgrade");
			point(context, "row 1");
			context.waitTicks(2);
			context.getInput().pressMouse(button);
			context.waitTicks(12);
			check(context.computeOnClient(client -> client.gui.screen() == null), "it makes room");
		}

		check(sent.equals(List.of("ahs Speed Ring", "bz Enchanted Sugar", "recipe Speed Ring")), "left, right and middle: " + sent);
		System.out.println("[mp] clicks sent " + sent);
		// Somewhere that is not SkyBlock.
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, true));
		command(context, "srng mp");
		context.waitForScreen(MpScreen.class);
		context.waitTicks(4);
		click(context, "row 1");
		context.waitTicks(3);
		check(sent.size() == 3 && context.computeOnClient(client -> client.gui.screen() instanceof MpScreen), "nothing happens outside of SkyBlock");
		context.takeScreenshot("mp-menu-elsewhere");
		context.runOnClient(client -> Config.get().settings.set(Settings.ONLY_SKYBLOCK, false));
		sent.clear();
		point(context, "row 3");
		context.waitTicks(3);
		context.takeScreenshot("mp-menu-third");

		for (String tab : List.of("Buy", "Craft", "Upgrade", "Recomb", "Soulbound")) {
			click(context, tab);
			context.waitTicks(3);

			if (context.computeOnClient(client -> locate(client.gui.screen(), "row 1") != null)) {
				point(context, "row 1");
				context.waitTicks(3);
			}

			context.takeScreenshot("mp-menu-" + tab.toLowerCase(java.util.Locale.ROOT));
		}

		var bound = context.computeOnClient(client -> ((MpScreen) client.gui.screen()).soulbound());
		System.out.println("[mp] soulbound " + bound.size() + ": " + bound.stream().map(u -> u.best().name() + " +" + u.best().gain()).toList());
		check(bound.size() > 24 && bound.stream().allMatch(u -> u.best().soulbound()), "all that are needed");
		context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		check(sent.isEmpty() && context.computeOnClient(client -> client.gui.screen() instanceof MpScreen), "nothing to open for a soulbound one: " + sent);
		context.getInput().scroll(-60);
		context.waitTicks(3);
		context.takeScreenshot("mp-menu-soulbound-end");
		click(context, "All");
		point(context, "row 5");
		context.getInput().scroll(-20);
		context.waitTicks(3);
		context.takeScreenshot("mp-menu-scrolled");

		for (String style : com.brolikefrfr.skyblockrngs.client.gui.Theme.STYLES) {
			context.runOnClient(client -> Config.get().settings.set(Settings.UI_STYLE, style));
			context.waitTicks(3);
			context.takeScreenshot("mp-menu-" + style.toLowerCase(java.util.Locale.ROOT));
		}

		context.runOnClient(client -> Config.get().settings.unset(Settings.UI_STYLE));

		for (int[] size : new int[][] {{1280, 720}, {854, 480}}) {
			context.getInput().resizeWindow(size[0], size[1]);
			context.waitTicks(4);
			context.takeScreenshot("mp-menu-" + size[0]);
		}

		context.getInput().resizeWindow(1920, 1080);
		context.runOnClient(client -> Config.get().settings.set(Settings.PRICES, false));
		context.waitTicks(25);
		context.takeScreenshot("mp-menu-no-prices");
		context.runOnClient(client -> Config.get().settings.unset(Settings.PRICES));
		click(context, "Close");
		context.waitForScreen(null);

		// Without the panel, the menu opens after every page was looked at and something is different.
		context.runOnClient(client -> Config.get().settings.set(Settings.MP_SIDE, "Off"));
		turnTo(context, world, 1, 3, read(context, () -> List.of(accessory("WOLF_TALISMAN", "UNCOMMON", false), accessory("REAPER_ORB", "MYTHIC", true),
				accessory("HEGEMONY_ARTIFACT", "LEGENDARY", false), accessory("CANDY_RELIC", "MYTHIC", true), missing("Bits Talisman"), missing("Slayen't Ring"))));
		openBag(world, "(2/3) Accessory Bag", two);
		context.waitTicks(10);
		openBag(world, "(3/3) Accessory Bag", three);
		context.waitTicks(10);
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitForScreen(MpScreen.class);
		check(read(context, () -> com.brolikefrfr.skyblockrngs.client.accessories.Upgrades.power(bag.owned())) == 143, "6 more");
		context.runOnClient(client -> client.gui.setScreen(null));
		RngsScreen menu = openMenu(context);
		context.runOnClient(client -> menu.open(Settings.MISC));
		context.waitTicks(4);
		context.takeScreenshot("mp-misc-tab");
		context.runOnClient(client -> {
			Config.get().settings.unset(Settings.MP_SIDE);
			Config.get().settings.unset(Settings.ONLY_SKYBLOCK);
			client.gui.setScreen(null);
		});
		context.getInput().resizeWindow(1280, 720);
		context.waitTicks(3);
	}

	/** Runs only when a local copy of the pack was put into the resourcepacks folder. It is not part of the mod. */
	private static void hypixelPack(ClientGameTestContext context) {
		String pack = "file/Hypixel SkyBlock.zip";
		boolean found = context.computeOnClient(client -> {
			client.options.guiScale().set(0);
			client.getResourcePackRepository().reload();
			return client.getResourcePackRepository().isAvailable(pack) && client.getResourcePackRepository().addPack(pack);
		});
		System.out.println("[pack] " + (found ? "testing with Hypixel's pack" : "not found, skipped"));

		if (!found) {
			return;
		}

		context.runOnClient(client -> client.reloadResourcePacks());
		context.waitTicks(20);
		context.waitFor(client -> client.gui.overlay() == null, 1200);
		List<RngItem> missing = read(context, () -> Registry.all().stream().filter(i -> i.packModel() != null
				&& !ItemStacks.modelLoaded(net.minecraft.resources.Identifier.parse(i.packModel()))).toList());
		check(missing.isEmpty(), "models missing from the pack: " + missing.stream().map(RngItem::id).toList());
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(5);
		openList(context);

		for (int part = 0; part < 6; part++) {
			context.takeScreenshot("pack-list-" + part);
			point(context, "Close");
			context.getInput().setCursorPos(960, 540);
			context.waitTick();
			context.getInput().scroll(-30);
			context.waitTicks(4);
		}

		context.runOnClient(client -> client.gui.setScreen(null));

		for (RngItem item : read(context, Registry::all)) {
			if (item.packModel() != null) {
				shot(context, "srng test " + item.id(), "pack-" + item.id(), 1500);
			}
		}

		List<String> gone = read(context, () -> Looks.names().stream().filter(n -> Looks.find(n).packModel() != null
				&& !ItemStacks.modelLoaded(net.minecraft.resources.Identifier.parse(Looks.find(n).packModel()))).toList());
		System.out.println("[pack] looks missing from the pack: " + gone.size() + " " + gone);
		wall(context, "pack-shards", read(context, () -> Looks.names().stream().filter(n -> n.endsWith(" Shard") || n.endsWith(" Fragment")).sorted().toList()));
	}

	private static double[] locate(net.minecraft.client.gui.screens.Screen screen, String label) {
		return screen instanceof RngsScreen menu ? menu.locate(label) : screen instanceof HudEditorScreen editor ? editor.locate(label)
				: screen instanceof ItemListScreen list ? list.locate(label) : screen instanceof UiScreen other ? other.locate(label)
				: screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen ? com.brolikefrfr.skyblockrngs.client.gui.MpPanel.locate(label) : null;
	}

	private static void point(ClientGameTestContext context, String label) {
		context.waitFor(client -> locate(client.gui.screen(), label) != null, 60);
		double[] at = context.computeOnClient(client -> {
			double[] p = locate(client.gui.screen(), label);
			int scale = client.getWindow().getGuiScale();
			return new double[] {p[0] * scale, p[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTick();
	}

	/** Moves the real mouse to a control and presses it. */
	private static void click(ClientGameTestContext context, String label) {
		point(context, label);
		context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
	}

	private static RngsScreen openMenu(ClientGameTestContext context) {
		command(context, "srng");
		context.waitForScreen(RngsScreen.class);
		context.waitTicks(4);
		return context.computeOnClient(client -> (RngsScreen) client.gui.screen());
	}

	private static void menu(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(3);
		RngsScreen menu = openMenu(context);

		for (String page : List.of("Testing", "General", "Animation Studio", "Appearance", "Text", "Effects", "Sounds", "Items", "Filters", "Presets",
				"Drop History", "Advanced", "Miscellaneous")) {
			click(context, "page " + page);
			check(page.equals(read(context, menu::page)), "the sidebar should open " + page);
			context.waitTicks(4);
			context.takeScreenshot("page-" + page.toLowerCase(java.util.Locale.ROOT).replace(' ', '-'));
		}

		for (String style : com.brolikefrfr.skyblockrngs.client.gui.Theme.STYLES) {
			context.runOnClient(client -> Config.get().settings.set(Settings.UI_STYLE, style));

			for (String page : List.of("Testing", "Items", "General")) {
				context.runOnClient(client -> menu.open(page));
				context.waitTicks(3);
				context.takeScreenshot("style-" + style.toLowerCase(java.util.Locale.ROOT) + "-" + page.toLowerCase(java.util.Locale.ROOT));
			}

			click(context, "Menu style");
			context.waitTicks(2);
			context.takeScreenshot("style-" + style.toLowerCase(java.util.Locale.ROOT) + "-list");
			context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
			context.waitTicks(2);
		}

		context.runOnClient(client -> Config.get().settings.unset(Settings.UI_STYLE));

		// A switch, undo, redo and saving.
		click(context, "page Testing");
		click(context, "Master switch");
		check(!read(context, () -> Config.get().settings.on(Settings.ENABLED)), "the switch should turn the mod off");
		click(context, "Undo");
		check(read(context, () -> Config.get().settings.on(Settings.ENABLED)), "undo should turn it on again");
		click(context, "Redo");
		check(!read(context, () -> Config.get().settings.on(Settings.ENABLED)), "redo should turn it off");
		click(context, "Undo");

		// Every item has its own settings and inherits the rest.
		RngItem heart = Registry.find("warden_heart");
		context.runOnClient(client -> menu.edit(new Scope(null, heart), "Items"));
		context.waitTicks(3);
		context.takeScreenshot("item-details");
		context.runOnClient(client -> menu.open("Effects"));
		context.waitTicks(2);
		click(context, "Glow");
		check(!read(context, () -> Config.get().styleFor(heart).on(StyleOptions.GLOW)), "the glow should be off for this item");
		check(read(context, () -> Config.get().styleFor(Registry.find("chimera")).on(StyleOptions.GLOW)), "other items should not change");
		click(context, "Reset Glow");
		check(read(context, () -> Config.get().styleFor(heart).on(StyleOptions.GLOW)), "it should inherit again");
		context.runOnClient(client -> menu.edit(Scope.GLOBAL, "Items"));
		context.waitTicks(2);

		// Two items with the same name: one switch on and one off. They used to share one position and shake.
		context.runOnClient(client -> {
			Config.get().rule(Registry.find("legendary_ender_dragon")).enabled = true;
			Config.get().rule(Registry.find("epic_ender_dragon")).enabled = false;
		});
		click(context, "Find an item");
		context.getInput().typeChars("ender dragon");
		context.waitTicks(20);
		context.takeScreenshot("same-name-switches");
		click(context, "Show Ender Dragon Pet");
		check(!read(context, () -> Config.get().rule(Registry.find("legendary_ender_dragon")).enabled), "the first switch belongs to the first pet");
		context.waitTicks(20);
		context.takeScreenshot("same-name-switches-off");
		context.runOnClient(client -> {
			Config.get().rule(Registry.find("legendary_ender_dragon")).enabled = null;
			Config.get().rule(Registry.find("epic_ender_dragon")).enabled = null;
		});
		context.waitTicks(2);

		// Searching by typing.
		click(context, "Search settings");
		context.getInput().typeChars("glow");
		context.waitTicks(3);
		context.takeScreenshot("search");
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTicks(2);
		context.runOnClient(client -> menu.open("Animation Studio"));
		context.runOnClient(client -> Config.get().settings.set(Settings.KEYFRAME_EDITOR, true));
		context.runOnClient(client -> Config.get().style.set(StyleOptions.KEYFRAMES, true));
		context.waitTicks(3);
		point(context, "section Timing");
		context.getInput().scroll(-200);
		context.waitTicks(3);
		context.takeScreenshot("keyframes");
		context.runOnClient(client -> {
			Config.get().settings.unset(Settings.KEYFRAME_EDITOR);
			Config.get().style.clear();
		});

		context.runOnClient(client -> menu.open("Testing"));
		context.waitTicks(2);
		fullscreen(context, menu, "fullscreen");

		// Pop-ups.
		context.runOnClient(client -> menu.open("Appearance"));
		context.waitTicks(3);
		click(context, "Active preset");
		context.waitTicks(3);
		context.takeScreenshot("dropdown");
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTicks(2);
		click(context, "Close");
		context.waitTicks(2);
		context.takeScreenshot("closing");

		if (context.computeOnClient(client -> client.gui.screen() != null)) {
			click(context, "Discard changes");
		}

		context.waitForScreen(null);
		context.runOnClient(client -> Config.get().settings.set(Settings.UI_BLUR, 21));
		check(context.computeOnClient(client -> client.options.getMenuBackgroundBlurriness() == client.options.menuBackgroundBlurriness().get()),
				"other menus should keep the blur of the game");
		context.runOnClient(client -> Config.get().settings.unset(Settings.UI_BLUR));
	}

	/** Opens and closes the large preview, with the X and with Escape. */
	private static void fullscreen(ClientGameTestContext context, RngsScreen menu, String name) {
		click(context, "Fullscreen preview");
		check(read(context, menu::fullscreen), "the button should open the large preview");
		context.runOnClient(client -> menu.preview.seekTo(0.4f));
		context.waitTicks(4);
		context.takeScreenshot(name);

		if (context.computeOnClient(client -> client.level != null)) {
			int own = context.computeOnClient(client -> client.options.menuBackgroundBlurriness().get());
			click(context, "Blur");
			int blur = read(context, () -> Config.get().settings.integer(Settings.UI_BLUR));
			check(blur == 12 || blur == 13, "the slider should set the blur, not " + blur);
			check(context.computeOnClient(client -> client.options.getMenuBackgroundBlurriness()) == blur, "the menu should use its own blur");

			for (int value : new int[] {0, 25}) {
				context.runOnClient(client -> Config.get().settings.set(Settings.UI_BLUR, value));
				context.waitTicks(4);
				context.takeScreenshot(name + "-blur-" + value);
			}

			check(context.computeOnClient(client -> client.options.menuBackgroundBlurriness().get()) == own, "the setting of the game must not change");
			context.runOnClient(client -> Config.get().settings.unset(Settings.UI_BLUR));
		}

		click(context, "Play preview");
		check(read(context, menu.preview::playing), "the controls should work in fullscreen");
		click(context, "Exit fullscreen");
		check(!read(context, menu::fullscreen), "the X should close the large preview");
		click(context, "Fullscreen preview");
		context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
		context.waitTicks(2);
		check(!read(context, menu::fullscreen) && context.computeOnClient(client -> client.gui.screen()) == menu, "Escape should go back to the menu");
	}

	private static void hudEditor(ClientGameTestContext context) {
		command(context, "srng guis");
		context.waitForScreen(HudEditorScreen.class);
		context.waitTicks(20);
		click(context, "Grid off");
		context.takeScreenshot("hud-editor");
		point(context, "part Item");
		context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().moveCursor(300, 150);
		context.waitTicks(2);
		context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		float x = read(context, () -> Config.get().style.num(StyleOptions.POS_X));
		check(x > 0.1 && x < 0.22, "dragging should move the item, but it is at " + x);
		context.getInput().pressKey(GLFW.GLFW_KEY_LEFT);
		context.waitTick();
		check(read(context, () -> Config.get().style.num(StyleOptions.POS_X)) < x, "the arrow keys should move it back a little");
		context.takeScreenshot("hud-editor-moved");
		click(context, "Cancel");
		context.waitForScreen(null);
		check(read(context, () -> Config.get().style.num(StyleOptions.POS_X)) == 0, "cancel should put it back");

		// The displays of the page Miscellaneous are in the same editor.
		command(context, "srng guis");
		context.waitForScreen(HudEditorScreen.class);
		context.waitTicks(5);

		for (String part : List.of("Item cooldowns", "Ragnarock Strength")) {
			point(context, "part " + part);
			context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			context.waitTick();
			context.getInput().moveCursor(-400, part.startsWith("Item") ? 60 : -40);
			context.waitTicks(2);
			context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
			context.waitTicks(2);
		}

		context.takeScreenshot("hud-editor-misc");
		float moved = read(context, () -> Config.get().settings.num(Settings.COOLDOWN_X));
		check(moved < -0.15 && moved > -0.35, "dragging should move the cooldowns, but they are at " + moved);
		check(read(context, () -> Config.get().settings.num(Settings.RAGNAROCK_X)) < -0.15, "and the Strength");
		check(read(context, () -> Config.get().style.num(StyleOptions.POS_X)) == 0, "the item stays");
		click(context, "Cancel");
		context.waitForScreen(null);
		check(read(context, () -> Config.get().settings.num(Settings.COOLDOWN_X)) == 0, "cancel should put them back too");
	}

	private static void sizes(ClientGameTestContext context) {
		int[][] windows = {{1920, 1080}, {1440, 1080}, {2560, 1440}, {1366, 768}, {854, 480}};

		for (int[] window : windows) {
			for (int scale : new int[] {0, 2}) {
				context.runOnClient(client -> client.options.guiScale().set(scale));
				context.getInput().resizeWindow(window[0], window[1]);
				context.waitTicks(4);
				RngsScreen menu = openMenu(context);

				for (String page : List.of("Testing", "Items", "Effects")) {
					context.runOnClient(client -> menu.open(page));
					context.waitTicks(4);
					context.takeScreenshot("size-" + window[0] + "x" + window[1] + "-gui" + scale + "-" + page.toLowerCase(java.util.Locale.ROOT));
				}

				context.runOnClient(client -> client.gui.setScreen(null));
				shot(context, "srng test warden_heart", "size-" + window[0] + "x" + window[1] + "-gui" + scale + "-reveal", 1500);
			}
		}
	}
}
