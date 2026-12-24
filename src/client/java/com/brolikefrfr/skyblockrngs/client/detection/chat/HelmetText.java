package com.brolikefrfr.skyblockrngs.client.detection.chat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.HelmetRoll;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;

/** Reads what the High Class Archfiend Helmet did to a drop. */
final class HelmetText {
	/** "JACKPOT! You just DOUBLED a Refined Tungsten!". The amount is the one before the helmet. */
	private static final Pattern OWN = Pattern.compile("^\\s*(?:JACKPOT|WOMP WOMP)!\\s+(?:You|Your High Class Archfiend Helmet) just (?<how>DOUBLED|DELETED) "
			+ "(?:an? )?(?<item>.+?)(?: x(?<amount>\\d[\\d,]*))?!?\\s*$", Pattern.CASE_INSENSITIVE);
	/** The last line of a dye announcement, which everyone sees: "Miraculously, this item was DOUBLED by their High Class Archfiend Helmet!". */
	private static final Pattern ANNOUNCED = Pattern.compile("^\\s*(?:Miraculously|Tragically), this item was (?<how>DOUBLED|DELETED) by their High Class Archfiend Helmet!?\\s*$",
			Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
	private static final Pattern DYE = Pattern.compile("^\\s*(?:SUPER )?WOW! ");
	/** How long after a dye announcement its last line may arrive, when it is a message of its own. */
	private static final long DYE_TIME = 1500;

	private long ownDyeUntil = Long.MIN_VALUE;

	/** @param found the reward for the local player in the same message, or null */
	HelmetRoll read(ChatMessage message, Reward found) {
		if (DYE.matcher(message.plain()).find()) {
			ownDyeUntil = found != null ? message.time() + DYE_TIME : Long.MIN_VALUE;
		}

		Matcher matcher = ANNOUNCED.matcher(message.plain());

		if (matcher.find()) {
			boolean own = message.time() <= ownDyeUntil;
			ownDyeUntil = Long.MIN_VALUE;
			return own ? new HelmetRoll(doubled(matcher), null) : null;
		}

		matcher = OWN.matcher(message.plain());

		if (!matcher.matches()) {
			return null;
		}

		String title = doubled(matcher) ? "JACKPOT!" : "WOMP WOMP!";
		Reward reward = RewardText.read(message, matcher.start("item"), matcher.group("item"), title, null, Drop.Origin.HELMET);

		if (reward != null && matcher.group("amount") != null) {
			reward = reward.withQuantity(RewardText.number(matcher.group("amount")));
		}

		return reward == null ? null : new HelmetRoll(doubled(matcher), reward);
	}

	void reset() {
		ownDyeUntil = Long.MIN_VALUE;
	}

	private static boolean doubled(Matcher matcher) {
		return matcher.group("how").equalsIgnoreCase("DOUBLED");
	}
}