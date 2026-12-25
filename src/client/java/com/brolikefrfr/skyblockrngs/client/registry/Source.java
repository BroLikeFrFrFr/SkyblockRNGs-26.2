package com.brolikefrfr.skyblockrngs.client.registry;

import java.util.List;
import java.util.regex.Pattern;

/**
 * One way to get a drop, with its own base chance. Mobs with the same chance share one entry.
 *
 * @param chance base chance in percent, or 0 when it is not random or not published
 * @param mobs   the mobs that drop it, empty for any other source
 * @param from   the source when it is not a mob, for example "Vanguard Corpse", or null
 * @param when   all of these have to be in the message or the place for this source, may be empty
 * @param runic  for drops of any Runic mob: the lowest level of the mob, otherwise 0
 * @param stat   the stat that raises the chance
 */
public record Source(double chance, List<String> mobs, String from, List<Pattern> when, int runic, Stat stat) {
	public enum Stat {
		NONE(""), MAGIC_FIND("Magic Find"), OVERBLOOM("Overbloom");

		public final String title;

		Stat(String title) {
			this.title = title;
		}
	}

	/** Every point of the stat adds one percent of the base chance. */
	public double chance(double amount) {
		return Math.min(100, stat == Stat.NONE ? chance : chance * (1 + Math.max(0, amount) / 100));
	}

	/** The chance with the Magic Find from a drop message. */
	public double withMagicFind(double magicFind) {
		return chance(stat == Stat.MAGIC_FIND ? magicFind : 0);
	}

	public String label() {
		return from != null ? from : String.join(", ", mobs);
	}

	/** Whether this is one source, instead of several mobs that have the same chance. */
	public boolean single() {
		return from != null || mobs.size() == 1;
	}

	Source of(String mob) {
		return mobs.isEmpty() ? this : new Source(chance, List.of(mob), null, when, runic, stat);
	}

	/** This source with a chance that is already worked out, so that no stat changes it any more. */
	public Source exactly(double percent) {
		return new Source(percent, mobs, from, when, runic, Stat.NONE);
	}

	public Source withBase(double percent) {
		return new Source(percent, mobs, from, when, runic, stat);
	}
}
