package com.brolikefrfr.skyblockrngs.client.commands;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

import com.brolikefrfr.skyblockrngs.SkyblockRNGs;
import com.brolikefrfr.skyblockrngs.client.SkyblockRNGsClient;
import com.brolikefrfr.skyblockrngs.client.accessories.AccessoryBag;
import com.brolikefrfr.skyblockrngs.client.animation.AnimationQueue;
import com.brolikefrfr.skyblockrngs.client.animation.TestRun;
import com.brolikefrfr.skyblockrngs.client.animation.presets.Presets;
import com.brolikefrfr.skyblockrngs.client.config.Config;
import com.brolikefrfr.skyblockrngs.client.config.ItemRule;
import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.DropDetector;
import com.brolikefrfr.skyblockrngs.client.detection.DropFilter;
import com.brolikefrfr.skyblockrngs.client.detection.SkyBlock;
import com.brolikefrfr.skyblockrngs.client.detection.chat.ChatMessage;
import com.brolikefrfr.skyblockrngs.client.detection.chat.RewardParser;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;
import com.brolikefrfr.skyblockrngs.client.gui.Calculator;
import com.brolikefrfr.skyblockrngs.client.gui.ChecklistMenuScreen;
import com.brolikefrfr.skyblockrngs.client.gui.ChecklistScreen;
import com.brolikefrfr.skyblockrngs.client.gui.HudEditorScreen;
import com.brolikefrfr.skyblockrngs.client.gui.ItemListScreen;
import com.brolikefrfr.skyblockrngs.client.gui.MpScreen;
import com.brolikefrfr.skyblockrngs.client.gui.RngsScreen;
import com.brolikefrfr.skyblockrngs.client.gui.Scope;
import com.brolikefrfr.skyblockrngs.client.history.Checklist;
import com.brolikefrfr.skyblockrngs.client.history.History;
import com.brolikefrfr.skyblockrngs.client.pricing.Prices;
import com.brolikefrfr.skyblockrngs.client.registry.Category;
import com.brolikefrfr.skyblockrngs.client.registry.ItemStacks;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Sections;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem.Kind;
import com.brolikefrfr.skyblockrngs.client.registry.Vincent;
import com.brolikefrfr.skyblockrngs.client.sound.Sounds;
import com.brolikefrfr.skyblockrngs.client.util.Colors;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Util;

/** Commands that exist only on the client. Nothing typed here is sent to the server. */
public final class RngsCommands {
	/** The last one is a common typo. */
	public static final List<String> NAMES = List.of("skyblockrngs", "srng", "sbrng", "srngs", "snrg");
	/** Groups for test commands, in the order shown by help. */
	public static final List<String> GROUPS = List.of("all", "enabled", "favourites", "dyes", "slayer", "blaze", "enderman", "revenant", "wolf", "spider",
			"vampire", "diana", "mining", "farming", "fishing", "foraging", "dungeons", "kuudra", "crimson", "dragons", "events", "pets", "books");
	private static final List<String> SLAYERS = List.of("blaze", "enderman", "revenant", "wolf", "spider", "vampire");
	private static final List<String> HELP = List.of("/srng - open the menu", "/srng items - every item with its picture, click one to test it",
			"/srng checklist - how many of every item you dropped", "/srng checklist unique - check off the items you have",
			"/srng mp - the next best Magical Power to get", "/srng dyes year <number> - the dyes Vincent boosts in that SkyBlock year", "/srng test <item> - preview one drop",
			"/srng test random [dye|slayer] - preview a random drop", "/srng test all|enabled|favourites|dyes|slayer|<category>|pets|books - preview a list",
			"/srng test stop|pause|resume|skip|previous|restart - control the list", "/srng test lootshare|meter <item> - preview a loot share or RNG Meter drop",
			"/srng test doubled|deleted <item> - preview what the High Class Archfiend Helmet does", "/srng test preset <name> - preview a preset", "/srng test sound <id> - play a sound", "/srng enable|disable|favourite|unfavourite <item>",
			"/srng list [dyes|enabled|disabled]", "/srng preset list|apply <name>|save <name>", "/srng guis - move everything around on the screen",
			"/srng toggle|reload|history|stats|debug|version", "/calc <equation> - do maths, for example /calc 1.5m * 3 + 20k");

	private RngsCommands() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) -> {
			NAMES.forEach(name -> dispatcher.register(root(name)));
			dispatcher.register(literal("calc").executes(c -> fail(c, "Write an equation behind it, like /calc 5 * (20 + 3) or /calc 1.5m / 20k."))
					.then(argument("equation", StringArgumentType.greedyString()).executes(RngsCommands::calc)));
		});
	}

	public static List<RngItem> group(String name) {
		Config config = Config.get();
		Stream<RngItem> all = Registry.all().stream();
		return (switch (name) {
			case "all" -> all;
			case "enabled" -> all.filter(i -> DropFilter.enabled(i, config));
			case "favourites" -> all.filter(i -> config.ruleOrNull(i) != null && config.ruleOrNull(i).favourite);
			case "slayer" -> all.filter(i -> SLAYERS.contains(i.category().id()));
			case "pets" -> all.filter(i -> i.kind() == Kind.PET);
			case "books" -> all.filter(i -> i.kind() == Kind.BOOK);
			default -> all.filter(i -> Sections.in(i, Category.byId(name)));
		}).toList();
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> root(String name) {
		return literal(name)
				.executes(c -> open(() -> new RngsScreen(null)))
				.then(literal("help").executes(c -> {
					HELP.forEach(line -> c.getSource().sendFeedback(Component.literal(line).withStyle(ChatFormatting.GRAY)));
					return 1;
				}))
				.then(literal("items").executes(c -> open(() -> new ItemListScreen(null))))
				.then(literal("checklist").executes(c -> open(() -> new ChecklistScreen(null, false)))
						.then(literal("unique").executes(c -> open(() -> new ChecklistScreen(null, true)))))
				.then(literal("checklists").executes(c -> open(() -> new ChecklistMenuScreen(null))))
				.then(literal("mp").executes(c -> open(() -> new MpScreen(null))))
				.then(literal("dyes").executes(c -> dyes(c, thisYear())).then(literal("year").executes(c -> dyes(c, thisYear()))
						.then(argument("number", IntegerArgumentType.integer()).executes(c -> dyes(c, IntegerArgumentType.getInteger(c, "number"))))))
				.then(test())
				.then(literal("enable").then(item(i -> rule(i, r -> r.enabled = true, " will always be shown."))))
				.then(literal("disable").then(item(i -> rule(i, r -> r.enabled = false, " will not be shown."))))
				.then(literal("favourite").then(item(i -> rule(i, r -> r.favourite = true, " is a favourite."))))
				.then(literal("unfavourite").then(item(i -> rule(i, r -> r.favourite = false, " is no longer a favourite."))))
				.then(literal("list").executes(c -> list(c, "all"))
						.then(literal("dyes").executes(c -> list(c, "dyes")))
						.then(literal("enabled").executes(c -> list(c, "enabled")))
						.then(literal("disabled").executes(c -> list(c, "disabled"))))
				.then(preset())
				.then(literal("toggle").executes(c -> {
					Config config = Config.get();
					boolean on = !config.settings.on(Settings.ENABLED);
					config.settings.set(Settings.ENABLED, on);
					config.save();
					return say(c, on ? "Turned on." : "Turned off.");
				}))
				.then(literal("reload").executes(c -> {
					Config.get().load();
					Calculator.reload();
					History.INSTANCE.load();
					Checklist.INSTANCE.load(History.INSTANCE.newest());
					AccessoryBag.INSTANCE.load();
					Sounds.refresh();
					return say(c, "Settings, presets, sounds and history were read again.");
				}))
				.then(literal("history").executes(RngsCommands::history))
				.then(literal("stats").executes(RngsCommands::stats))
				.then(literal("guis").executes(c -> open(() -> new HudEditorScreen(null, Scope.GLOBAL))))
				.then(literal("version").executes(c -> say(c, "Version " + version() + " for Minecraft " + net.minecraft.SharedConstants.getCurrentVersion().name())))
				.then(literal("debug").executes(RngsCommands::debug)
						.then(literal("simulate").then(argument("message", StringArgumentType.greedyString()).executes(RngsCommands::simulate))));
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> test() {
		LiteralArgumentBuilder<FabricClientCommandSource> test = literal("test").executes(c -> open(() -> new ItemListScreen(null)));
		TestRun run = AnimationQueue.INSTANCE.tests;
		GROUPS.forEach(group -> test.then(literal(group).executes(c -> start(c, group))));
		test.then(literal("random").executes(c -> random(c, "all")).then(literal("dye").executes(c -> random(c, "dyes")))
				.then(literal("slayer").executes(c -> random(c, "slayer"))));
		test.then(control("stop", run::stop));
		test.then(control("pause", run::pause));
		test.then(control("resume", run::resume));
		test.then(control("skip", run::skip));
		test.then(control("previous", run::previous));
		test.then(control("restart", run::restart));
		test.then(literal("lootshare").then(item(i -> preview(Calculator.test(i).withLootshare()))));
		test.then(literal("meter").then(item(i -> preview(Calculator.test(i).withMeter()))));
		test.then(literal("doubled").then(item(i -> preview(Calculator.test(i).withQuantity(2)))));
		test.then(literal("deleted").then(item(i -> preview(Calculator.test(i).asDeleted()))));
		test.then(literal("preset").then(presetName(name -> {
			AnimationQueue.INSTANCE.preview(Calculator.test(Registry.find("warden_heart")), Presets.values(name));
			return null;
		})));
		test.then(literal("sound").then(argument("id", StringArgumentType.greedyString())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(Stream.concat(Sounds.custom().stream(),
						BuiltInRegistries.SOUND_EVENT.keySet().stream().map(Object::toString)), builder))
				.executes(c -> {
					String id = StringArgumentType.getString(c, "id");
					String full = id.contains(":") ? id : "minecraft:" + id;
					return Sounds.play(full, 1, 1) ? say(c, "Playing " + full + ".") : fail(c, "There is no sound called " + full + ".");
				})));
		test.then(item(i -> preview(Calculator.test(i))));
		return test;
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> preset() {
		return literal("preset")
				.then(literal("list").executes(c -> say(c, "Presets: " + String.join(", ", Presets.names()) + ". Active: " + Config.get().preset + ".")))
				.then(literal("apply").then(presetName(name -> {
					Config config = Config.get();
					config.preset = name;
					config.style.clear();
					config.save();
					return "Now using the preset " + name + ".";
				})))
				.then(literal("save").then(argument("name", StringArgumentType.greedyString()).executes(c -> {
					String error = Presets.save(StringArgumentType.getString(c, "name"), Config.get().globalStyle());
					return error == null ? say(c, "Saved the preset.") : fail(c, error);
				})));
	}

	private static LiteralArgumentBuilder<FabricClientCommandSource> control(String name, Runnable action) {
		return literal(name).executes(c -> {
			if (!AnimationQueue.INSTANCE.tests.running()) {
				return fail(c, "No preview is running.");
			}

			action.run();
			return 1;
		});
	}

	/** An item argument; {@code action} returns the reply. */
	private static RequiredArgumentBuilder<FabricClientCommandSource, String> item(Function<RngItem, String> action) {
		return argument("item", StringArgumentType.word())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(Registry.ids(), builder))
				.executes(c -> {
					String id = StringArgumentType.getString(c, "item");
					RngItem found = Registry.find(id);

					if (found == null || !found.listed()) {
						return fail(c, "Unknown item: " + id + ". Press Tab to see all items.");
					}

					return say(c, action.apply(found));
				});
	}

	private static RequiredArgumentBuilder<FabricClientCommandSource, String> presetName(Function<String, String> action) {
		return argument("name", StringArgumentType.greedyString())
				.suggests((c, builder) -> SharedSuggestionProvider.suggest(Presets.names(), builder))
				.executes(c -> {
					String name = Presets.get(StringArgumentType.getString(c, "name"));
					return name == null ? fail(c, "There is no preset with that name.") : say(c, action.apply(name));
				});
	}

	private static String rule(RngItem item, java.util.function.Consumer<ItemRule> change, String message) {
		change.accept(Config.get().rule(item));
		Config.get().save();
		return item.name() + message;
	}

	/** Tests only show the animation. They write nothing in the chat. */
	private static String preview(Drop drop) {
		AnimationQueue.INSTANCE.preview(drop);
		return null;
	}

	private static int random(CommandContext<FabricClientCommandSource> c, String group) {
		List<RngItem> items = group(group);
		return say(c, preview(Calculator.test(items.get((int) (Math.random() * items.size())))));
	}

	private static int start(CommandContext<FabricClientCommandSource> c, String group) {
		List<Drop> drops = group(group).stream().map(Calculator::test).toList();

		if (drops.isEmpty()) {
			return fail(c, group.equals("favourites") ? "You have no favourites yet. Use /srng favourite <item>." : "This list is empty.");
		}

		AnimationQueue.INSTANCE.tests.start(drops);
		return drops.size();
	}

	private static int list(CommandContext<FabricClientCommandSource> c, String filter) {
		Config config = Config.get();
		List<RngItem> items = filter.equals("disabled") ? Registry.all().stream().filter(i -> !DropFilter.enabled(i, config)).toList() : group(filter);
		String names = String.join(", ", items.stream().limit(60).map(RngItem::id).toList());
		return say(c, items.size() + " items: " + names + (items.size() > 60 ? " and " + (items.size() - 60) + " more. The menu shows all of them." : ""));
	}

	private static int history(CommandContext<FabricClientCommandSource> c) {
		List<History.Entry> entries = History.INSTANCE.newest();

		if (entries.isEmpty()) {
			return say(c, "No drops yet. Previews are not counted.");
		}

		say(c, "Latest drops:");
		entries.stream().limit(10).forEach(e -> c.getSource().sendFeedback(Component.literal(" " + e.name() + (e.quantity() > 1 ? " x" + e.quantity() : "")
				+ (e.price() == null ? "" : " - " + Prices.format(e.price(), false) + " coins")).withStyle(ChatFormatting.GRAY)));
		return entries.size();
	}

	private static int stats(CommandContext<FabricClientCommandSource> c) {
		History history = History.INSTANCE;
		History.Entry best = history.best();
		return say(c, history.totalDrops() + " drops, " + history.today() + " today. Known value: " + Prices.format(history.totalValue(), false) + " coins."
				+ (history.mostCommon() == null ? "" : " Most common: " + history.mostCommon() + ".") + (best == null ? "" : " Best: " + best.name() + "."));
	}

	private static int debug(CommandContext<FabricClientCommandSource> c) {
		boolean pack = ItemStacks.modelLoaded(net.minecraft.resources.Identifier.parse(Registry.find("divans_alloy").packModel()));
		say(c, "In SkyBlock: " + yes(SkyBlock.active()) + ". Hypixel resource pack: " + (pack ? "loaded" : "not loaded, using fallback textures")
				+ ". Waiting drops: " + AnimationQueue.INSTANCE.waiting() + ".");
		say(c, "Last detection: " + DropDetector.lastDecision());
		return say(c, Prices.INSTANCE.status());
	}

	private static String yes(boolean value) {
		return value ? "yes" : "no";
	}

	/** Runs the real chat reader on a typed message. The result is a preview and is never counted. */
	private static int simulate(CommandContext<FabricClientCommandSource> c) {
		String text = StringArgumentType.getString(c, "message").replaceAll("&([0-9a-fk-or])", "\u00A7$1");
		RewardParser parser = new RewardParser();
		Reward reward = parser.parse(ChatMessage.of(Component.literal(text), Minecraft.getInstance().getUser().getName(), Util.getMillis()));

		boolean helmet = reward == null && parser.roll() != null && parser.roll().reward() != null;

		if (reward == null && !helmet) {
			return fail(c, "This message is not a drop for you.");
		}

		Drop d = helmet ? parser.roll().drop() : reward.toDrop(reward.item());
		d = DropDetector.withSource(d);
		String reason = DropFilter.reject(d, Config.get(), Prices.INSTANCE.worth(d));

		if (reason != null) {
			return fail(c, d.name() + " would be hidden: " + reason + ".");
		}

		return say(c, preview(d.withLabel("TEST")));
	}

	private static int calc(CommandContext<FabricClientCommandSource> c) {
		String equation = StringArgumentType.getString(c, "equation").strip();

		try {
			return say(c, equation + " = " + Equation.format(Equation.solve(equation)));
		} catch (Equation.Mistake e) {
			return fail(c, e.getMessage());
		}
	}

	private static int thisYear() {
		return Vincent.year(System.currentTimeMillis());
	}

	/** The dyes that Vincent boosts in a SkyBlock year. */
	private static int dyes(CommandContext<FabricClientCommandSource> c, int year) {
		if (year < Vincent.FIRST_YEAR || year > Vincent.LAST_YEAR) {
			return fail(c, "Pick a year from " + Vincent.FIRST_YEAR + " to " + Vincent.LAST_YEAR + ". This is year " + thisYear() + ".");
		}

		long now = System.currentTimeMillis();
		String when = year == thisYear() ? "now, ends in " + time(Vincent.begins(year + 1) - now) : year < thisYear() ? "over" : "starts in " + time(Vincent.begins(year) - now);
		Vincent.Picks picks = Vincent.picks(year);
		say(c, "Vincent's dyes in year " + year + " (" + when + "):");
		c.getSource().sendFeedback(boost("2x", picks.doubled()));
		c.getSource().sendFeedback(boost("2x", picks.alsoDoubled()));
		c.getSource().sendFeedback(boost("3x", picks.tripled()));
		return 1;
	}

	private static Component boost(String times, RngItem dye) {
		// Dark dyes could not be read in chat.
		int color = Colors.mix(dye.color(), 0xFFFFFF, Math.max(0, 0.5f - Colors.luminance(dye.color())) * 1.6f) & 0xFFFFFF;
		MutableComponent line = Component.literal(" " + times + " ").withStyle(times.equals("3x") ? ChatFormatting.GOLD : ChatFormatting.GREEN);
		return line.append(Component.literal(dye.name()).withColor(color));
	}

	/** For example "3d 4h", "4h 10m" or "10m". */
	private static String time(long millis) {
		long minutes = Math.max(1, millis / 60_000);
		long days = minutes / 1440;
		long hours = minutes / 60 % 24;
		return days > 0 ? String.format(java.util.Locale.ROOT, "%,dd %dh", days, hours) : hours > 0 ? hours + "h " + minutes % 60 + "m" : minutes + "m";
	}

	private static int open(Supplier<net.minecraft.client.gui.screens.Screen> screen) {
		SkyblockRNGsClient.openNextTick(screen);
		return 1;
	}

	public static String version() {
		return FabricLoader.getInstance().getModContainer(SkyblockRNGs.MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString();
	}

	/** @param text null for no reply */
	private static int say(CommandContext<FabricClientCommandSource> c, String text) {
		if (text != null) {
			c.getSource().sendFeedback(message(text, ChatFormatting.WHITE));
		}

		return 1;
	}

	private static int fail(CommandContext<FabricClientCommandSource> c, String text) {
		c.getSource().sendError(message(text, ChatFormatting.RED));
		return 0;
	}

	private static Component message(String text, ChatFormatting color) {
		return Component.literal("[SkyblockRNGs] ").withColor(0xE79BFF).append(Component.literal(text).withStyle(color));
	}
}
