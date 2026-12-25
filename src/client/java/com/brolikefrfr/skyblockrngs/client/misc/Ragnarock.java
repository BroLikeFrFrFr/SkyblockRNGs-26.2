package com.brolikefrfr.skyblockrngs.client.misc;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How much Strength Ragnarock gives. The game only says "CASTING", so the amount comes from the weapon itself: its Strength
 * times what the ability says, normally 1.5.
 */
public final class Ragnarock {
	static final String ID = "RAGNAROCK_AXE";
	private static final Pattern STRENGTH = Pattern.compile("^\\W*Strength: \\+(?<amount>[\\d,]+(?:\\.\\d+)?)");
	private static final Pattern TIMES = Pattern.compile("(?<times>\\d+(?:\\.\\d+)?)x this weapon's");
	private static final Pattern LASTS = Pattern.compile("Strength for (?<seconds>\\d+)s");
	private static final Pattern CHANNEL = Pattern.compile("CASTING IN (?<seconds>\\d+(?:\\.\\d+)?)?");
	/** The text in the action bar may stay a little longer than the ability. */
	private static final long AFTER = 3000;
	private double strength;
	private double times = 1.5;
	private long length = 10_000;
	private boolean channel;
	private long channelEnds;
	private long activeUntil = Long.MIN_VALUE / 2;
	private double gained;

	/** @param lore the lines of the held Ragnarock without colours */
	void hold(List<String> lore) {
		strength = 0;

		for (String line : lore) {
			Matcher matcher = STRENGTH.matcher(line);

			if (matcher.find()) {
				strength = Double.parseDouble(matcher.group("amount").replace(",", ""));
				break;
			}
		}

		// The description is broken into short lines.
		String text = String.join(" ", lore).replaceAll("[^\\p{Alnum}.'+:, ]+", " ").replaceAll(" +", " ");
		Matcher matcher = TIMES.matcher(text);
		times = matcher.find() ? Double.parseDouble(matcher.group("times")) : 1.5;
		matcher = LASTS.matcher(text);
		length = matcher.find() ? Long.parseLong(matcher.group("seconds")) * 1000 : 10_000;
	}

	void actionBar(String plain, long now) {
		Matcher matcher = CHANNEL.matcher(plain);

		if (matcher.find()) {
			long left = matcher.group("seconds") == null ? 3000 : Math.round(Double.parseDouble(matcher.group("seconds")) * 1000);
			channelEnds = !channel || Math.abs(channelEnds - now - left) > 1200 ? now + left : channelEnds;
			channel = true;
		} else if (plain.contains("CANCELLED")) {
			cancel();
		} else if (plain.contains("CASTING") && (channel || now > activeUntil + AFTER)) {
			channel = false;
			activeUntil = now + length;
			gained = strength * times;
		}
	}

	void chat(String plain) {
		if (plain.contains("Ragnarock was cancelled")) {
			cancel();
		}
	}

	private void cancel() {
		channel = false;
	}

	/** Milliseconds until the Strength starts, or 0 when nothing is being cast. */
	long casting(long now) {
		// Without a new message the cast ended in some other way, for example by leaving.
		channel &= now < channelEnds + AFTER;
		return channel ? Math.max(1, channelEnds - now) : 0;
	}

	/** Milliseconds that the Strength still lasts. */
	public long left(long now) {
		return Math.max(0, activeUntil - now);
	}

	/** For example "+562.5 Strength". */
	public String gained() {
		return text(gained);
	}

	static String text(double amount) {
		return "+" + String.format(Locale.ROOT, "%,.1f", amount).replaceFirst("\\.0$", "") + " Strength";
	}

	void clear() {
		channel = false;
		activeUntil = Long.MIN_VALUE / 2;
	}
}
