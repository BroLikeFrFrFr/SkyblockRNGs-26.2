package com.brolikefrfr.skyblockrngs.client.detection.chat;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.DropClass;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;

/** The single-line reward messages. */
final class Handlers {
	private static final String RANK = "(?:\\[[^\\]]+]\\s*)?";

	/** Slayers, Diana, fishing, dungeons and most other mobs: "VERY RARE DROP!  (Judgement Core) (+208% Magic Find)". */
	private static final class TitledDrops implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile(
				"^\\s*(?<title>(?<class>PRAY (?:TO )?RNGESUS|RNGESUS INCARNATE|INSANE|CRAZY RARE|VERY RARE|FISHING RARE|RARE)(?: DROP)?!?)\\s+(?<body>\\S.*)$");
		private static final Pattern SENTENCE = Pattern.compile("^You (?:dug out|dropped|found|caught)(?: an?)? (?<item>.+?)!?$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());

			if (!matcher.matches()) {
				return null;
			}

			String title = matcher.group("title");
			boolean incarnate = title.startsWith("RNGESUS INCARNATE");

			if (!incarnate && !title.contains("DROP") || incarnate && !title.endsWith("!")) {
				return null;
			}

			DropClass dropClass = switch (matcher.group("class")) {
				case "RARE", "FISHING RARE" -> DropClass.RARE;
				case "VERY RARE" -> DropClass.VERY_RARE;
				case "CRAZY RARE" -> DropClass.CRAZY_RARE;
				case "INSANE" -> DropClass.INSANE;
				case "RNGESUS INCARNATE" -> DropClass.INCARNATE;
				default -> DropClass.RNGESUS;
			};
			String body = matcher.group("body");
			int start = matcher.start("body");
			Matcher sentence = SENTENCE.matcher(body);

			if (sentence.matches()) {
				start += sentence.start("item");
				body = sentence.group("item");
			}

			return RewardText.read(message, start, body, title.endsWith("!") ? title : title + "!", dropClass, Drop.Origin.DROP);
		}
	}

	/** "WOW! Player found a Celeste Dye!" is sent to everyone, so the name has to match. More lines may follow in the same message. */
	private static final class Dyes implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile(
				"(?s)^\\s*(?<title>(?:SUPER )?WOW!)\\s+" + RANK + "(?<player>\\w{1,16}) (?<how>found|lootshared) an? (?<item>.+? Dye)!.*$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());

			if (!matcher.matches() || !matcher.group("player").equalsIgnoreCase(message.ownName())) {
				return null;
			}

			Reward reward = RewardText.read(message, matcher.start("item"), matcher.group("item"), matcher.group("title"), null, Drop.Origin.DYE);
			reward = reward == null ? null : reward.withMagicFind(RewardText.magicFind(message.plain()));
			return reward == null || matcher.group("how").equals("found") ? reward : shared(reward, null);
		}
	}

	/** "PET DROP! Baby Yeti (+168% Magic Find)" and "[MVP+] Player has obtained [Lvl 1] Bal!". */
	private static final class Pets implements RewardHandler {
		private static final Pattern DROP = Pattern.compile("^\\s*PET DROP!\\s+(?<item>\\S.*)$");
		private static final Pattern OBTAINED = Pattern.compile("^" + RANK + "(?<player>\\w{1,16}) has obtained (?<item>\\[Lvl 1] .+?)!$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = DROP.matcher(message.plain());

			if (!matcher.matches()) {
				matcher = OBTAINED.matcher(message.plain());

				if (!matcher.matches() || !matcher.group("player").equalsIgnoreCase(message.ownName())) {
					return null;
				}
			}

			return RewardText.read(message, matcher.start("item"), matcher.group("item"), "PET DROP!", null, Drop.Origin.PET);
		}
	}

	/** "Wow! Player found a Phoenix pet!" is sent to everyone. The item tells which rarity it is. */
	private static final class Announcements implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile("^\\s*Wow!\\s+" + RANK + "(?<player>\\w{1,16}) found an? (?<item>.+?) [Pp]et!.*$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());
			return matcher.matches() && matcher.group("player").equalsIgnoreCase(message.ownName())
					? RewardText.read(message, matcher.start("item"), matcher.group("item"), "WOW!", null, Drop.Origin.REWARD) : null;
		}
	}

	/** "RARE REWARD! Player found a Recombobulator 3000 in their Obsidian Chest!". */
	private static final class Chests implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile(
				"^\\s*RARE REWARD!\\s+" + RANK + "(?<player>\\w{1,16}) found an? (?<item>.+?) in their .+? Chest!?\\s*$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());
			return matcher.matches() && matcher.group("player").equalsIgnoreCase(message.ownName())
					? RewardText.read(message, matcher.start("item"), matcher.group("item"), "RARE REWARD!", null, Drop.Origin.CHEST) : null;
		}
	}

	/** Treasure from fishing: "GREAT CATCH! You caught a [Lvl 1] Squid!", with or without an icon in front. */
	private static final class Catches implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile(
				"^[^\\p{L}\\p{N}\\[<]*(?<title>(?:GOOD|GREAT|OUTSTANDING) CATCH!)\\s+You (?:caught|found) (?:an? )?(?<item>.+?)[.!]?\\s*$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());
			return matcher.matches() ? RewardText.read(message, matcher.start("item"), matcher.group("item"), matcher.group("title"), null, Drop.Origin.CATCH) : null;
		}
	}

	/** "TROPHY FISH! You caught a Lavahorse DIAMOND!" and "TROPHY FROG! You caught Common Frog DIAMOND!". The other tiers are common. */
	private static final class Trophies implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile(
				"^[^\\p{L}\\p{N}\\[<]*(?<title>TROPHY (?:FISH|FROG)!)\\s+You caught (?:an? )?(?<item>.+? DIAMOND(?: x\\d+)?)[.!]?\\s*$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());
			return matcher.matches() ? RewardText.read(message, matcher.start("item"), matcher.group("item"), matcher.group("title"), null, Drop.Origin.CATCH) : null;
		}
	}

	/** "RARE CROP! Cropie (+97)". */
	private static final class Crops implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile("^\\s*(?<title>(?<class>(?:VERY |CRAZY )?RARE) CROP!)\\s+(?<item>\\S.*)$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());

			if (!matcher.matches()) {
				return null;
			}

			DropClass dropClass = switch (matcher.group("class")) {
				case "RARE" -> DropClass.RARE;
				case "VERY RARE" -> DropClass.VERY_RARE;
				default -> DropClass.CRAZY_RARE;
			};
			return RewardText.read(message, matcher.start("item"), matcher.group("item"), matcher.group("title"), dropClass, Drop.Origin.CROP);
		}
	}

	/** "LOOT SHARE You received a Glacite Walker Shard for assisting Player!". */
	private static final class LootShare implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile("^\\s*LOOT SHARE!?\\s+You received (?:an? )?(?<item>.+?)(?: for assisting " + RANK
				+ "(?<helped>\\w{1,16})| from " + RANK + "(?<other>\\w{1,16}) catching .+)?!\\s*$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());

			if (!matcher.matches()) {
				return null;
			}

			Reward reward = RewardText.read(message, matcher.start("item"), matcher.group("item"), "LOOT SHARE!", null, Drop.Origin.REWARD);
			return reward == null ? null : shared(reward, matcher.group("helped") != null ? matcher.group("helped") : matcher.group("other"));
		}
	}

	/** Winter gifts: "SANTA TIER! Cryopowder Shard gift with Player!". */
	private static final class Gifts implements RewardHandler {
		private static final Pattern PATTERN = Pattern.compile("^\\s*(?<title>(?:RARE|SWEET|SANTA(?: TIER)?|PARTY(?: TIER)?)!)\\s+(?<item>[^:]+?) gift with .+$");

		@Override
		public Reward read(ChatMessage message) {
			Matcher matcher = PATTERN.matcher(message.plain());
			return matcher.matches() ? RewardText.read(message, matcher.start("item"), matcher.group("item"), matcher.group("title"), null, Drop.Origin.REWARD) : null;
		}
	}

	static final List<RewardHandler> ALL = List.of(new TitledDrops(), new Dyes(), new Pets(), new Announcements(), new Chests(), new Catches(), new Trophies(), new Crops(), new LootShare(), new Gifts());

	private Handlers() {
	}

	private static Reward shared(Reward r, String helped) {
		return new Reward(r.name(), r.nameColor(), r.title(), r.titleColor(), r.dropClass(), r.quantity(), r.magicFind(), r.origin(), true, helped, r.meter(), r.context());
	}
}
