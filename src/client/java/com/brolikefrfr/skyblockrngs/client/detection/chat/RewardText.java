package com.brolikefrfr.skyblockrngs.client.detection.chat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.detection.Drop;
import com.brolikefrfr.skyblockrngs.client.detection.DropClass;
import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;

/** Finds the item name, amount and Magic Find in the part of a message that follows its title. */
final class RewardText {
	private static final Pattern MAGIC_FIND = Pattern.compile("\\s*\\(\\+?(?<value>[\\d,.]+%?)[^()]*Magic Find[^()]*\\)[.!]?\\s*$", Pattern.CASE_INSENSITIVE);
	/** Fortune numbers such as (+134&#x2618;) and notes such as (automatically donated) or (Cocoaleech). */
	private static final Pattern NOTE = Pattern.compile("\\s+\\((?!\\d+\\)x)[^()]*\\)[.!]?\\s*$");
	private static final Pattern WRAPPED = Pattern.compile("^\\((?<inner>(?:[^()]|\\([^()]*\\))+)\\)$");
	private static final Pattern BOOK = Pattern.compile("^Enchanted Book \\((?<inner>[^()]+)\\)$");
	private static final Pattern LEADING_AMOUNT = Pattern.compile("^\\(?(?<amount>\\d[\\d,]*)\\)?x\\s+");
	private static final Pattern TRAILING_AMOUNT = Pattern.compile("\\s+x(?<amount>\\d[\\d,]*)$");
	/** Shards from loot share: "3 Paragon Shards". */
	private static final Pattern SHARDS = Pattern.compile("^(?<amount>\\d[\\d,]*) (?<name>\\S.* Shard)s?$");
	private static final Pattern DECORATION = Pattern.compile("^(?:\\[Lvl \\d+]\\s*|[^\\p{L}\\p{N}(\\[]+)+");

	private RewardText() {
	}

	/** The Magic Find at the end of a line, or null. */
	static String magicFind(String text) {
		return text.lines().map(MAGIC_FIND::matcher).filter(Matcher::find).map(m -> m.group("value")).findFirst().orElse(null);
	}

	/** @param start index of the first character in the original message, for the colour */
	static Reward read(ChatMessage message, int start, String body, String title, DropClass dropClass, Drop.Origin origin) {
		String magicFind = null;
		int amount = 1;
		String name = body.stripTrailing();
		int at = start;
		Matcher matcher = MAGIC_FIND.matcher(name);

		if (matcher.find()) {
			magicFind = matcher.group("value");
			name = name.substring(0, matcher.start());
		}

		matcher = BOOK.matcher(name.strip());

		if (matcher.matches()) {
			at += name.indexOf('(') + 1;
			name = matcher.group("inner");
		} else {
			matcher = NOTE.matcher(name);

			while (matcher.find()) {
				name = name.substring(0, matcher.start());
				matcher = NOTE.matcher(name);
			}
		}

		matcher = WRAPPED.matcher(name.strip());

		if (matcher.matches()) {
			at += name.indexOf('(') + 1;
			name = matcher.group("inner");
		}

		at += name.length() - name.stripLeading().length();
		name = name.strip();
		matcher = LEADING_AMOUNT.matcher(name);

		if (matcher.find()) {
			amount = number(matcher.group("amount"));
			at += matcher.end();
			name = name.substring(matcher.end());
		}

		matcher = TRAILING_AMOUNT.matcher(name);

		if (matcher.find()) {
			amount = number(matcher.group("amount"));
			name = name.substring(0, matcher.start());
		}

		matcher = SHARDS.matcher(name);

		if (matcher.matches()) {
			amount = number(matcher.group("amount"));
			at += matcher.start("name");
			name = matcher.group("name");
		}

		matcher = DECORATION.matcher(name);

		if (matcher.find()) {
			at += matcher.end();
			name = name.substring(matcher.end());
		}

		name = name.strip();

		if (name.codePoints().noneMatch(Character::isLetter)) {
			return null;
		}

		int first = message.plain().length() - message.plain().stripLeading().length();
		return new Reward(name, message.text().colorAt(at), title, message.text().colorAt(first), dropClass, amount, magicFind, origin, false, null,
				message.plain().contains("RNG Meter"), title + "\n" + message.plain());
	}

	static int number(String digits) {
		try {
			return Math.max(1, Integer.parseInt(digits.replace(",", "")));
		} catch (NumberFormatException e) {
			return 1;
		}
	}
}
