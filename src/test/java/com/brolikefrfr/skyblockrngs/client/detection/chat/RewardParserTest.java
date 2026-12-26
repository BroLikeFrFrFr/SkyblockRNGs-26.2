package com.brolikefrfr.skyblockrngs.client.detection.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.brolikefrfr.skyblockrngs.client.config.Settings;
import com.brolikefrfr.skyblockrngs.client.config.Values;
import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.DropClass;
import com.brolikefrfr.skyblockrngs.client.detection.DropFilter;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;

import net.minecraft.network.chat.Component;

/** Messages marked as real were published by other open projects or the wiki. The rest are made up and say so. */
class RewardParserTest {
	private static Reward parse(String message) {
		return parse(new RewardParser(), message, 0);
	}

	private static Reward parse(RewardParser parser, String message, long time) {
		return parser.parse(ChatMessage.of(Component.literal(message.replace('&', '\u00A7')), "Steve", time));
	}

	/** Real messages (names and numbers filled in): message, expected name, expected SkyBlock ID. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			&b&lRARE DROP! &r&7(&r&f&r&7(2)x &r&f&r&9Revenant Viscera&r&7) &r&b(+216% &r&b✯ Magic Find&r&b)|Revenant Viscera|REVENANT_VISCERA
			&5&lVERY RARE DROP!  &r&7(&r&f&r&5Revenant Catalyst&r&7) &r&b(+216% &r&b✯ Magic Find&r&b)|Revenant Catalyst|REVENANT_CATALYST
			&9&lVERY RARE DROP!  &r&7(&r&f&r&5◆ Endersnake Rune I&r&7) &r&b(+216% &r&b✯ Magic Find&r&b)|Endersnake Rune I|ENDERSNAKE_RUNE;1
			&d&lCRAZY RARE DROP!  &r&7(&r&f&r&fPocket Espresso Machine&r&7) &r&b(+216% &r&b✯ Magic Find&r&b)|Pocket Espresso Machine|POCKET_ESPRESSO_MACHINE
			&5&lVERY RARE DROP!  &r&7(&r&9Bane of Arthropods VI&r&7)|Bane of Arthropods VI|BANE_OF_ARTHROPODS;6
			&6&lPET DROP! &r&5Baby Yeti &r&b(+&r&b168% &r&b✯ Magic Find&r&b)|Baby Yeti|BABY_YETI;3
			&6&lPET DROP! &r&5Slug &6(&6+1300☘)|Slug|SLUG;3
			&6&lPET DROP! &r&6Rat|Rat|RAT;4
			&6&lPET DROP! &r&6Slug &e(&e+78)|Slug|SLUG;4
			&6⛃ &r&6&lGREAT CATCH! &r&fYou caught a &r&7[Lvl 1] &r&6Squid&r&f!|Squid|SQUID;4
			&6&lRARE REWARD! &r&bSteve &r&efound a &r&6Recombobulator 3000 &r&ein their Obsidian Chest&r&e!|Recombobulator 3000|RECOMBOBULATOR_3000
			&6&lRARE DROP! &r&eYou dug out a &r&9Griffin Feather&r&e!|Griffin Feather|GRIFFIN_FEATHER
			&6&lRARE DROP! &9Mutant Nether Wart &8x9 &e(&e+134☘)|Mutant Nether Wart|MUTANT_NETHER_STALK
			&6&lRARE CROP! &r&f&r&9Cropie &r&b(&r&6+97&r&b)|Cropie|CROPIE
			&6&lVERY RARE CROP! &r&f&r&9Burrowing Spores|Burrowing Spores|BURROWING_SPORES
			&b[MVP&r&c+&r&b] Steve&r&f &r&ehas obtained &r&a&r&7[Lvl 1] &r&6Bal&r&e!|Bal|BAL;4
			&c&lSANTA TIER! &r&6Cryopowder Shard &r&egift with &r&7MicrosoftDotInc&r&7&r&e!|Cryopowder Shard|CRYOPOWDER_SHARD
			""")
	void readsRealMessages(String message, String name, String skyblockId) {
		Reward reward = parse(message);
		assertNotNull(reward, message);
		assertEquals(name, reward.name());
		assertNotNull(reward.item(), name + " should be in the list");
		assertEquals(skyblockId, reward.item().skyblockId());
	}

	/** Formats of two other open projects, with the symbol of the game in front. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			&6? &r&6&lTROPHY FISH! &r&fYou caught &r&fBlobfish &r&b&lDIAMOND&r&f!|BLOBFISH_DIAMOND|1
			? TROPHY FISH! You caught a Lavahorse DIAMOND!|LAVA_HORSE_DIAMOND|1
			? TROPHY FISH! You caught an Obfuscated-1 DIAMOND x2!|OBFUSCATED_FISH_1_DIAMOND|2
			? TROPHY FROG! You caught Common Frog DIAMOND!|COMMON_FROG_DIAMOND|1
			? TROPHY FROG! You caught a Puddle Jumper DIAMOND!|PUDDLE_JUMPER_DIAMOND|1
			""")
	void readsDiamondTrophies(String message, String skyblockId, int amount) {
		Reward reward = parse(message.replace('?', '\uE02A'));
		assertNotNull(reward, message);
		assertEquals(skyblockId, reward.item().skyblockId());
		assertEquals(amount, reward.quantity());
	}

	@ParameterizedTest
	@ValueSource(strings = {"TROPHY FISH! You caught a Lavahorse GOLD!", "TROPHY FISH! You caught Blobfish BRONZE!", "TROPHY FROG! You caught a Tree Frog SILVER x2!",
			"NEW DISCOVERY: Mana Ray DIAMOND", "Alex: TROPHY FISH! You caught a Lavahorse DIAMOND!", "[MVP+] Alex: TROPHY FISH! You caught a Lavahorse DIAMOND!"})
	void otherTrophiesAreNoDrops(String message) {
		assertNull(parse(message));
	}

	@Test
	void readsAmountsMagicFindAndClass() {
		Reward viscera = parse("&b&lRARE DROP! &r&7(&r&f&r&7(2)x &r&f&r&9Revenant Viscera&r&7) &r&b(+216% &r&b✯ Magic Find&r&b)");
		assertEquals(2, viscera.quantity());
		assertEquals("216%", viscera.magicFind());
		assertEquals(0x5555FF, viscera.nameColor());
		assertEquals(0x55FFFF, viscera.titleColor());
		assertEquals(DropClass.RARE, viscera.dropClass());
		assertEquals(9, parse("RARE DROP! Mutant Nether Wart x9 (+134☘)").quantity());
		assertEquals(48, parse("RARE DROP! You dropped 48x Enchanted Melon Slice!").quantity());
		assertEquals("Enchanted Melon Slice", parse("RARE DROP! You dropped 48x Enchanted Melon Slice!").name());
		assertEquals(3, parse("⛃ GREAT CATCH! You caught Giant Water Bug Shard x3!").quantity());
		assertEquals("Not Just a Pest Vinyl", parse("&6&lRARE DROP! &r&aNot Just a Pest Vinyl &r&6(Cocoaleech)").name());
	}

	@ParameterizedTest
	@ValueSource(strings = {"RARE DROP! Enchanted Book (+208% ✯ Magic Find)", "RARE DROP! Enchanted Book (+208 ✯ Magic Find)", "RARE DROP! Enchanted Book"})
	void recognisesBooksWithoutAName(String message) {
		assertTrue(parse(message).isUnnamedBook());
	}

	/** Wiki format of dye announcements. */
	@Test
	void readsOwnDyesOnly() {
		Reward found = parse("WOW! Steve found a Mythological Dye!");
		assertEquals("DYE_MYTHOLOGICAL", found.item().skyblockId());
		assertEquals(Drop.Origin.DYE, found.origin());
		Reward shared = parse("SUPER WOW! [MVP+] Steve lootshared an Archfiend Dye!");
		assertTrue(shared.lootshare());
		assertEquals("DYE_ARCHFIEND", shared.item().skyblockId());
		assertNull(parse("WOW! Alex found a Mythological Dye!"));
		assertNull(parse("SUPER WOW! Alex lootshared a Celeste Dye!"));
	}

	@Test
	void readsLootShare() {
		Reward reward = parse("LOOT SHARE You received a Glacite Walker Shard for assisting Mealoan!");
		assertTrue(reward.lootshare());
		assertEquals("Mealoan", reward.helped());
		assertEquals("Glacite Walker Shard", reward.name());
		reward = parse("LOOT SHARE! You received 2x Parakeet Shard from Alex catching a Parakeet!");
		assertEquals(2, reward.quantity());
		assertEquals("Alex", reward.helped());
	}

	/** Titles are real; these exact combinations are made up. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			INSANE DROP!  (Judgement Core) (+300% ✯ Magic Find)|INSANE|Judgement Core
			PRAY TO RNGESUS DROP!  (Warden Heart) (+300% ✯ Magic Find)|RNGESUS|Warden Heart
			PRAY RNGESUS DROP! Warden Heart|RNGESUS|Warden Heart
			RNGESUS INCARNATE! Dark Claymore|INCARNATE|Dark Claymore
			""")
	void readsTheRarestTitles(String message, DropClass dropClass, String name) {
		assertEquals(dropClass, parse(message).dropClass());
		assertEquals(name, parse(message).name());
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"Alex: RARE DROP! Warden Heart",
			"[MVP+] Alex: RARE DROP! Warden Heart (+300% Magic Find)",
			"[312] ♚ [MVP++] Alex: WOW! Steve found a Celeste Dye!",
			"Guild > [MVP+] Alex [Mod]: INSANE DROP! Judgement Core",
			"Party > Alex: PET DROP! Baby Yeti",
			"From [VIP] Alex: RARE REWARD! Steve found a Necron's Handle in their Obsidian Chest!",
			"To Alex: RARE DROP! Warden Heart",
			"Co-op > Alex: RARE DROP! Warden Heart",
			"[NPC] Maddox: RARE DROP! Warden Heart",
			"RARE REWARD! Alex found a Necron's Handle in their Obsidian Chest!",
			"[MVP+] Alex has obtained [Lvl 1] Bal!",
			"[MVP+] Steve has obtained Superboom TNT!",
			"   RNG Meter - 728,269 Stored XP",
			"RNG METER! Reselected the Enchanted Book (Rejuvenate I) for Catacombs - Floor 1! CLICK HERE to select a new drop!",
			"You set your Revenant Horror RNG Meter to drop Warden Heart!",
			"You bought Warden Heart for 90,000,000 coins!",
			"[Bazaar] Claimed 1x Warden Heart!",
			"Warden Heart",
			"RARE DROP!",
			"RARE DROP! ()",
			"INSANE Warden Heart",
			"⛃ GOOD CATCH! You caught 36,064 Coins!"
	})
	void ignoresEverythingElse(String message) {
		Reward reward = parse(message);
		assertTrue(reward == null || reward.item() == null, message);
	}

	@Test
	void hidesOwnDropMessages() {
		Values settings = new Values(Settings.SET);
		Reward heart = parse("INSANE DROP! Warden Heart");
		Reward common = parse("RARE DROP! Revenant Viscera");
		Reward unknown = parse("RARE DROP! Something Brand New");
		assertTrue(DropFilter.hidesMessage(heart, true, settings));
		assertTrue(DropFilter.hidesMessage(common, false, settings));
		assertTrue(DropFilter.hidesMessage(parse("RARE DROP! Enchanted Book"), false, settings));
		assertFalse(DropFilter.hidesMessage(unknown, false, settings), "nothing else would tell about it");
		settings.set(Settings.CHAT, "Hide animated");
		assertTrue(DropFilter.hidesMessage(heart, true, settings));
		assertFalse(DropFilter.hidesMessage(common, false, settings));
		settings.set(Settings.CHAT, "Show all");
		assertFalse(DropFilter.hidesMessage(heart, true, settings));
	}

	/** Real messages from the game log. */
	@Test
	void readsGardenVisitors() {
		RewardParser parser = new RewardParser();
		assertNull(parse(parser, "OFFER ACCEPTED with Spaceman (SPECIAL)", 0));
		assertNull(parse(parser, "", 1));
		assertNull(parse(parser, "  REWARDS", 2));
		assertNull(parse(parser, "    +75 Garden Experience", 3));
		assertNull(parse(parser, "    +100k Farming XP", 4));
		assertNull(parse(parser, "    +100 Brass", 5));
		Reward helmet = parse(parser, "    &7&cSpace Helmet", 6);
		assertEquals("DCTR_SPACE_HELM", helmet.item().skyblockId());
		assertEquals("OFFER ACCEPTED!", helmet.title());
		assertTrue(parser.inList());
		parse(parser, "    &7&6Overclocker 3000", 7);
		assertNull(parse(parser, "", 8));
		assertNull(parse(parser, "[NPC] Spaceman: &fYou are amazing, thank you so much.", 9));
		assertNull(parse(parser, "    Space Helmet", 10), "the list has ended");
		RewardParser other = new RewardParser();
		assertNull(parse(other, "[MVP+] Alex: OFFER ACCEPTED with Spaceman (SPECIAL)", 0));
		assertNull(parse(other, "    Space Helmet", 1), "another player wrote it");
	}

	/** A real message from the game log. */
	/** Formats from a real log. */
	@Test
	void readsShardsFromLootShare() {
		Reward reward = parse("&e&lLOOT SHARE! &fYou received &a3 &6Paragon Shards &ffor assisting &7Alex&f!");
		assertEquals("SHARD_PARAGON", reward.item().skyblockId());
		assertEquals(3, reward.quantity());
		assertEquals(0xFFAA00, reward.nameColor());
		assertTrue(reward.lootshare());
		assertEquals("Sphinx Shard", parse("LOOT SHARE! You received 1 Sphinx Shard for assisting Alex!").name());
	}

	@ParameterizedTest
	@ValueSource(strings = {"WOW! Steve did NOT find a Celeste Dye!", "SUPER WOW! Steve did NOT lootshare an Archfiend Dye!", "[SBO] RARE DROP! Paragon Shard",
			"[ Feesh] RARE DROP! Paragon Shard", "CHARM! You charmed the Empyrean Sphinx and received 3 Sphinx Shards!"})
	void messagesThatAreNoDrops(String message) {
		assertNull(parse(message));
	}

	@Test
	void readsParagonShard() {
		assertEquals("SHARD_PARAGON", parse("CRAZY RARE DROP! (Paragon Shard) (+139 Magic Find)").item().skyblockId());
	}

	/** The title is real, the list of items below it is made up in the same layout. */
	@Test
	void readsRewardLists() {
		RewardParser parser = new RewardParser();
		assertNull(parse(parser, "  &r&b&l&r&f&lVANGUARD &r&b&lCORPSE LOOT!", 0));
		assertNull(parse(parser, "    Glacite Powder x1,200", 10));
		assertEquals("SHATTERED_PENDANT", parse(parser, "    &6Shattered Locket", 20).item().skyblockId());
		assertTrue(parser.inList());
		parse(parser, "RARE DROP! Warden Heart", 25);
		assertFalse(parser.inList());
		assertNull(parse(parser, "▬▬▬▬▬▬▬▬▬▬▬▬", 30));
		assertNull(parse(parser, "    Shattered Locket", 40), "the list has ended");
		assertNull(parse(parser, "  CRYSTAL NUCLEUS LOOT BUNDLE", 50));
		assertNull(parse(parser, "    Divan's Alloy", 5000), "too long after the title");
		assertNull(parse(new RewardParser(), "    Shattered Locket", 0), "no title before it");
	}

	/** The first two are from screenshots of the game, the others from the wiki and from trackers of other mods. */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			&c&lWOMP WOMP! &eYou just &c&lDELETED &ea &9Frostbitten Dye&e!|false|Frostbitten Dye|1
			&a&lJACKPOT! &eYou just &a&lDOUBLED &ea &5Refined Tungsten&e!|true|Refined Tungsten|1
			JACKPOT! You Just DOUBLED an End Stone Idol!|true|End Stone Idol|1
			JACKPOT! Your High Class Archfiend Helmet just DOUBLED a Enchanted Book (Chimera I)!|true|Chimera I|1
			JACKPOT! You just DOUBLED a Shattered Locket x2!|true|Shattered Locket|2
			WOMP WOMP! You just DELETED 64x Enchanted Bone!|false|Enchanted Bone|64
			""")
	void readsWhatTheHelmetDid(String message, boolean doubled, String name, int amount) {
		RewardParser parser = new RewardParser();
		assertNull(parse(parser, message, 0), "it is not a drop message");
		assertEquals(doubled, parser.roll().doubled());
		assertEquals(name, parser.roll().reward().name());
		assertEquals(amount, parser.roll().reward().quantity());
	}

	@ParameterizedTest
	@ValueSource(strings = {"[MVP+] Alex: JACKPOT! You just DOUBLED a Warden Heart!", "Party > Alex: WOMP WOMP! You just DELETED a Warden Heart!", "JACKPOT! You won 5 coins!",
			"Miraculously, this item was DOUBLED by their High Class Archfiend Helmet!", "RARE DROP! Warden Heart"})
	void otherMessagesAreNotAboutTheHelmet(String message) {
		RewardParser parser = new RewardParser();
		parse(parser, message, 0);
		assertNull(parser.roll());
	}
}