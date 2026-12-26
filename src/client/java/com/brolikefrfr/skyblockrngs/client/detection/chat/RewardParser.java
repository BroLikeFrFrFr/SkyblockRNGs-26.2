package com.brolikefrfr.skyblockrngs.client.detection.chat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.HelmetRoll;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;

/** Reads chat in order. It remembers when a list of rewards is being printed over several lines. */
public final class RewardParser {
	/** Glacite corpses, the Crystal Nucleus, the Fossil Excavator and opened dungeon or Kuudra chests print a title followed by indented items. */
	private static final Pattern BLOCK = Pattern.compile("^\\s{2,}(?<title>CRYSTAL NUCLEUS LOOT BUNDLE|EXCAVATION COMPLETE|[A-Z]+ CORPSE LOOT!|(?:[A-Z]+ )?CHEST REWARDS)\\s*$");
	/** Garden visitors print the same kind of list, for example "OFFER ACCEPTED with Spaceman (SPECIAL)". */
	private static final Pattern VISITOR = Pattern.compile("^\\s*(?<title>OFFER ACCEPTED) with .+ \\([A-Z ]+\\)\\s*$");
	private static final Pattern BLOCK_LINE = Pattern.compile("^\\s{2,}(?<item>\\S.*)$");
	private static final Pattern SEPARATOR = Pattern.compile("^\\s*[-=\u25AC]{8,}\\s*$");
	/** The second line of a dye announcement, when it is a message of its own. */
	private static final Pattern DYE_CHANCE = Pattern.compile("^\\s*An unbelievable 1/\\d.* chance!.*$");
	private static final long BLOCK_TIME = 1500;
	private static final int BLOCK_LINES = 60;

	private String block;
	private Drop.Origin blockOrigin;
	private long blockEnds;
	private int blockLines;
	private boolean inList;
	private final HelmetText helmet = new HelmetText();
	private HelmetRoll roll;

	/** @return the reward for the local player in this message, or null */
	public Reward parse(ChatMessage message) {
		Reward reward = read(message);
		roll = helmet.read(message, reward);
		return reward;
	}

	private Reward read(ChatMessage message) {
		String plain = message.plain();
		inList = false;
		Matcher matcher = BLOCK.matcher(plain);
		matcher = matcher.matches() ? matcher : VISITOR.matcher(plain);

		if (matcher.matches()) {
			block = matcher.group("title");
			blockOrigin = block.endsWith("CHEST REWARDS") ? Drop.Origin.CHEST : Drop.Origin.REWARD;
			blockEnds = message.time() + BLOCK_TIME;
			blockLines = 0;
			return null;
		}

		for (RewardHandler handler : Handlers.ALL) {
			Reward reward = handler.read(message);

			if (reward != null) {
				return reward;
			}
		}

		if (block != null) {
			matcher = BLOCK_LINE.matcher(plain);

			if (plain.contains("JACKPOT!") || plain.contains("WOMP WOMP!")) {
				// The helmet may speak between the lines of a list.
				return null;
			} else if (message.time() > blockEnds || ++blockLines > BLOCK_LINES || !plain.isBlank() && !matcher.matches() || SEPARATOR.matcher(plain).matches()) {
				block = null;
			} else if (matcher.matches()) {
				inList = true;
				Reward reward = RewardText.read(message, matcher.start("item"), matcher.group("item"), block.endsWith("!") ? block : block + "!", null, blockOrigin);
				// The list also holds ordinary loot and headings, so only listed items count.
				return reward != null && !reward.isUnnamedBook() && reward.item() != null ? reward : null;
			}
		}

		return null;
	}

	/** Whether the last reward was a line in a list of rewards, instead of a message of its own. */
	public boolean inList() {
		return inList;
	}

	/** What the last message said about the High Class Archfiend Helmet, or null. It can come together with a reward. */
	public HelmetRoll roll() {
		return roll;
	}

	/** Whether this message only tells the chance of the dye that was announced before it. */
	public static boolean tellsChance(String plain) {
		return DYE_CHANCE.matcher(plain).matches();
	}

	public static String magicFind(String plain) {
		return RewardText.magicFind(plain);
	}

	public void reset() {
		block = null;
		helmet.reset();
	}
}
