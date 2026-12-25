package com.brolikefrfr.skyblockrngs.client.misc;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.world.item.ItemStack;

/**
 * Counts down the abilities of items. A countdown starts with the player's own click. What the game answers corrects it:
 * the mana in the action bar, "on cooldown for 5s" and "not enough mana". Nothing is ever sent or clicked.
 */
public final class Cooldowns {
	private static final Pattern MANA = Pattern.compile("-[\\d,]+ Mana \\((?<name>[^)]+)\\)");
	private static final Pattern BUSY = Pattern.compile("^\\W*This ability is on cooldown for (?:(?<minutes>\\d+)m ?)?(?:(?<seconds>\\d+(?:\\.\\d+)?)s)?");
	private static final Pattern NO_MANA = Pattern.compile("(?i)not (?:have )?enough mana");
	/** An answer of the game belongs to a click this shortly before. */
	private static final long ANSWER = 2000;
	/** The game only tells whole seconds, so smaller differences are kept. */
	private static final long INEXACT = 1200;

	/** @param left milliseconds until it is ready, 0 when it is */
	public record Row(String name, ItemStack icon, long left, long total) {
	}

	private static final class Running {
		final Ability ability;
		final ItemStack icon;
		final long start;
		long end;

		Running(Ability ability, ItemStack icon, long start, long end) {
			this.ability = ability;
			this.icon = icon;
			this.start = start;
			this.end = end;
		}
	}

	private final Map<String, Running> running = new LinkedHashMap<>();
	private List<Ability> held = List.of();
	private ItemStack icon;
	private Ability clicked;
	private long clickedAt;
	private String manaShown = "";

	/** The item in the hand changed. */
	public void hold(List<Ability> abilities, ItemStack stack) {
		held = abilities;
		icon = stack;
	}

	public void click(boolean left, boolean sneaking, long now) {
		List<Ability> fitting = held.stream().filter(a -> left ? a.left() : a.right()).filter(a -> sneaking || !a.sneak()).toList();
		boolean sneak = fitting.stream().anyMatch(Ability::sneak);

		for (Ability ability : fitting) {
			// While sneaking, the ability for sneaking goes first.
			if (ability.sneak() == sneak) {
				clicked = ability;
				clickedAt = now;

				if (left(ability, now) == 0) {
					start(ability, icon, now, ability.cooldown());
				}

				return;
			}
		}
	}

	private void start(Ability ability, ItemStack stack, long now, long time) {
		running.remove(ability.key());
		running.put(ability.key(), new Running(ability, stack, now, now + time));
	}

	private long left(Ability ability, long now) {
		Running r = running.get(ability.key());
		return r == null ? 0 : Math.max(0, r.end - now);
	}

	/** Reads "-500 Mana (Ragnarock)", which the game shows when an ability really worked. */
	public void actionBar(String plain, long now) {
		Matcher matcher = MANA.matcher(plain);
		String name = matcher.find() ? matcher.group("name") : "";
		boolean fresh = !name.equals(manaShown);
		manaShown = name;

		if (NO_MANA.matcher(plain).find()) {
			cancel(now);
		} else if (fresh && !name.isEmpty()) {
			held.stream().filter(a -> a.name().equals(name)).findFirst().ifPresent(ability -> {
				Running r = running.get(ability.key());

				// The click already started it, unless it worked again earlier than expected.
				if (r == null || now >= r.end || now - r.start > ANSWER) {
					start(ability, icon, now, ability.cooldown());
				}
			});
		}
	}

	public void chat(String plain, long now) {
		Matcher matcher = BUSY.matcher(plain);

		if (NO_MANA.matcher(plain).find()) {
			cancel(now);
		} else if (matcher.find() && clicked != null && now - clickedAt <= ANSWER) {
			double seconds = (matcher.group("minutes") == null ? 0 : 60 * Double.parseDouble(matcher.group("minutes")))
					+ (matcher.group("seconds") == null ? 0 : Double.parseDouble(matcher.group("seconds")));
			long left = Math.round(seconds * 1000);
			Running r = running.get(clicked.key());

			if (left > 0 && Math.abs(left(clicked, now) - left) > INEXACT) {
				start(clicked, r == null ? icon : r.icon, now - Math.max(0, clicked.cooldown() - left), Math.max(clicked.cooldown(), left));
			}
		}
	}

	/** The click did nothing. */
	private void cancel(long now) {
		Running r = clicked == null || now - clickedAt > ANSWER ? null : running.get(clicked.key());

		if (r != null && now - r.start <= ANSWER) {
			running.remove(clicked.key());
		}
	}

	/**
	 * @param ready also the abilities of the held item that are ready
	 * @param keep  also items that are not held any more
	 */
	public List<Row> rows(long now, boolean ready, boolean keep) {
		running.values().removeIf(r -> now >= r.end);
		List<Row> rows = new ArrayList<>();

		for (Ability ability : held) {
			Running r = running.get(ability.key());

			if (r != null || ready) {
				rows.add(new Row(ability.name(), icon, r == null ? 0 : r.end - now, ability.cooldown()));
			}
		}

		if (keep) {
			running.values().stream().filter(r -> !held.contains(r.ability)).forEach(r -> rows.add(new Row(r.ability.name(), r.icon, r.end - now, r.ability.cooldown())));
		}

		return rows;
	}

	public void clear() {
		running.clear();
		held = List.of();
		clicked = null;
		manaShown = "";
	}

	/** For example "12s", "4.5s" or "1m 05s". */
	public static String time(long left) {
		if (left < 10_000) {
			return String.format(java.util.Locale.ROOT, "%.1fs", Math.ceil(left / 100.0) / 10);
		}

		long seconds = (left + 999) / 1000;
		return seconds < 60 ? seconds + "s" : seconds < 3600 ? String.format("%dm %02ds", seconds / 60, seconds % 60) : String.format("%dh %02dm", seconds / 3600, seconds / 60 % 60);
	}
}
