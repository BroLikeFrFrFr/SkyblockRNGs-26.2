package com.brolikefrfr.skyblockrngs.client.detection;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Source;
import com.brolikefrfr.skyblockrngs.client.registry.Sources;

/** Works out which source a drop came from, because every source has its own base chance. */
final class SourceFinder {
	/** Dye announcements state the chance: "An unbelievable 1/50,000 (0.002%) chance! (+300 Magic Find)". */
	private static final Pattern ODDS = Pattern.compile("unbelievable 1/(?<odds>\\d[\\d,]*(?:\\.\\d+)?)", Pattern.CASE_INSENSITIVE);
	/** Vincent doubles or triples the chance of some dyes. */
	private static final int MOST = 3;

	private SourceFinder() {
	}

	/** Whether the message leaves open which of several sources it was, so that it helps to wait for more. */
	static boolean open(Drop drop) {
		return Sources.of(drop.item()).size() > 1 && odds(drop.context()) <= 0;
	}

	/**
	 * @param killed the source from a mob that just died, or null
	 * @param place  see {@link Place}
	 */
	static Drop find(Drop drop, Source killed, String place) {
		RngItem item = drop.item();

		// The chances of an item with a note are not its own, for example those of the same pet in another rarity.
		if (item == null || item.note() != null) {
			return drop;
		}

		List<Source> all = Sources.of(item);
		String text = drop.context() + "\n" + place;
		Source source = Sources.from(item, text, true);

		if (source == null) {
			source = killed != null ? killed : all.size() == 1 ? all.getFirst() : Sources.from(item, text, false);
		}

		double stated = odds(drop.context());
		source = stated > 0 ? stated(all, source, stated, MagicFind.parse(drop.magicFind())) : source;
		return source == null ? drop : drop.withSource(source);
	}

	/** @return the stated chance in percent, or 0 */
	static double odds(String text) {
		Matcher matcher = ODDS.matcher(text);

		if (!matcher.find()) {
			return 0;
		}

		double odds = MagicFind.parse(matcher.group("odds"));
		return odds >= 1 ? 100 / odds : 0;
	}

	/** The stated chance is normally the base chance. When it only fits a source without the Magic Find, it was already counted. */
	private static Source stated(List<Source> all, Source known, double stated, double magicFind) {
		double without = stated / (1 + Math.max(0, magicFind) / 100);
		Source base = match(all, known, stated);
		Source counted = magicFind <= 0 ? null : match(all.stream().filter(s -> s.stat() == Source.Stat.MAGIC_FIND).toList(), known, without);

		if (counted != null && (base == null || known != null && !fits(known, stated) && fits(known, without))) {
			return counted.withBase(without);
		} else if (base != null) {
			return base.withBase(stated);
		}

		Source.Stat stat = known != null ? known.stat() : all.isEmpty() ? Source.Stat.NONE : all.getFirst().stat();
		return new Source(stated, known == null ? List.of() : known.mobs(), known == null ? null : known.from(), List.of(), 0, stat);
	}

	private static Source match(List<Source> all, Source known, double percent) {
		if (known != null && fits(known, percent)) {
			return known;
		}

		for (int times = 1; times <= MOST; times++) {
			for (Source source : all) {
				if (fits(source, percent, times)) {
					return source;
				}
			}
		}

		return null;
	}

	private static boolean fits(Source source, double percent) {
		return fits(source, percent, 1) || fits(source, percent, 2) || fits(source, percent, MOST);
	}

	/** Dye chance accessories add up to 7 percent of the chance. */
	private static boolean fits(Source source, double percent, int times) {
		double ratio = source.chance() <= 0 ? 0 : percent / source.chance();
		return ratio > times * 0.985 && ratio < times * 1.085;
	}
}
