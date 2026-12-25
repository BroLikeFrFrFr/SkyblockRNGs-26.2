package com.brolikefrfr.skyblockrngs.client.detection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.detection.chat.StyledText;
import com.brolikefrfr.skyblockrngs.client.registry.Registry;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;
import com.brolikefrfr.skyblockrngs.client.registry.Source;
import com.brolikefrfr.skyblockrngs.client.registry.Sources;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/**
 * Remembers which SkyBlock mobs are near the player and which of them died. SkyBlock writes the name of a mob on an
 * invisible armour stand above it. The chance of a drop depends on the mob and its tier. This only reads what the game
 * already shows.
 */
final class Kills {
	static final Kills INSTANCE = new Kills();
	/** Mobs that die further away count too, for bows and loot share, but only when no closer mob has the drop. */
	private static final double CLOSE = 16;
	private static final double RANGE = 32;
	private static final int SCAN_TICKS = 4;
	/** How long after a kill its drop message may arrive. */
	private static final long RECENT = 5000;
	/** A mob that died this shortly before is more likely the one than an earlier one. */
	private static final long JUST_NOW = 1500;
	/** The loot of a boss that is announced in chat, such as a dragon, has to be picked up first. */
	private static final long BOSS_RECENT = 60_000;
	private static final int MAX_TAGS = 4000;
	private static final int PURPLE = 0xAA00AA;
	private static final Pattern OWNER = Pattern.compile("^\\W*Spawned by: (?:\\[[^\\]]+] ?)?(?<name>\\w+)");
	private static final Pattern DOWN = Pattern.compile("^\\s*(?<boss>[A-Z][A-Z' ]+) DOWN!\\s*$");
	/** How sure it is that this mob dropped it. */
	private static final int SURE = 0;
	private static final int FAR = 1;
	private static final int GONE = 2;

	/** @param owner who spawned a slayer boss, or null for any other mob */
	private record Near(Entity entity, Sources.Mob mob, String owner) {
	}

	private record Tag(Entity entity, Sources.Mob mob, String owner) {
	}

	private record Kill(Sources.Mob mob, long time, long until, int doubt) {
	}

	private final Map<Integer, Near> near = new HashMap<>();
	private final Map<String, Optional<Sources.Mob>> tags = new HashMap<>();
	private final List<Kill> recent = new ArrayList<>();
	private Object level;
	private int ticks;

	void tick(Minecraft client, long now) {
		if (client.level != level) {
			level = client.level;
			near.clear();
			recent.clear();
		}

		if (ticks++ % SCAN_TICKS == 0) {
			scan(client, now);
		}

		recent.removeIf(kill -> now > kill.until);

		for (Entity entity : client.level.entitiesForRendering()) {
			// The death animation counts up from 1, so every mob is seen exactly once.
			if (entity instanceof LivingEntity living && living.deathTime == 1 && isMob(living)) {
				died(client, near.remove(entity.getId()), now, false);
			}
		}
	}

	private void died(Minecraft client, Near mob, long now, boolean gone) {
		if (mob == null || mob.mob == null || mob.owner != null && !mob.owner.equals(client.getUser().getName())) {
			return;
		}

		double distance = mob.entity.distanceToSqr(client.player);

		if (distance <= CLOSE * CLOSE) {
			recent.add(new Kill(mob.mob, now, now + RECENT, gone ? GONE : SURE));
		} else if (!gone && distance <= RANGE * RANGE) {
			recent.add(new Kill(mob.mob, now, now + RECENT, FAR));
		}
	}

	/** Reads "SUPERIOR DRAGON DOWN!" and the same message of other bosses. */
	void read(String message, long now) {
		Matcher down = DOWN.matcher(message);
		Sources.Mob boss = down.matches() ? Sources.mob(down.group("boss"), false) : null;

		if (boss != null) {
			recent.add(new Kill(boss, now, now + BOSS_RECENT, SURE));
		}
	}

	/** Where an item came from, when a mob that just died drops it, or null. */
	Source source(RngItem item, long now) {
		for (long time : new long[] {JUST_NOW, BOSS_RECENT}) {
			for (int doubt = SURE; doubt <= GONE; doubt++) {
				int most = doubt;
				Source source = Sources.from(item, recent.stream().filter(kill -> kill.doubt == most && now <= kill.until && now - kill.time <= time).map(Kill::mob).toList());

				if (source != null) {
					return source;
				}
			}
		}

		return null;
	}

	/** The book that a mob dropped which just died, when it can only be that one. Otherwise null, because it is never guessed. */
	RngItem onlyBook(long now) {
		List<RngItem> books = Registry.all().stream().filter(i -> i.kind() == RngItem.Kind.BOOK && source(i, now) != null).toList();
		return books.size() == 1 && Registry.withoutCommonBooks(books.getFirst().category()) ? books.getFirst() : null;
	}

	private static boolean isMob(LivingEntity entity) {
		return !(entity instanceof LocalPlayer) && !(entity instanceof ArmorStand);
	}

	private void scan(Minecraft client, long now) {
		List<Tag> found = new ArrayList<>();
		List<LivingEntity> living = new ArrayList<>();

		for (Iterator<Near> it = near.values().iterator(); it.hasNext();) {
			Near mob = it.next();

			if (client.level.getEntity(mob.entity.getId()) != mob.entity) {
				// Some mobs are taken away without a death animation.
				it.remove();
				died(client, mob, now, true);
			}
		}

		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity.distanceToSqr(client.player) > RANGE * RANGE) {
				continue;
			}

			if (entity instanceof LivingEntity mob && isMob(mob) && mob.isAlive()) {
				living.add(mob);
			}

			if (entity.getCustomName() != null) {
				String text = entity.getCustomName().getString();
				Matcher owner = OWNER.matcher(text.replaceAll("\u00A7.", ""));

				if (owner.find()) {
					found.add(new Tag(entity, null, owner.group("name")));
				} else {
					mobOf(entity.getCustomName(), text).ifPresent(mob -> found.add(new Tag(entity, mob, null)));
				}
			}
		}

		if (found.isEmpty()) {
			return;
		}

		Optional<Sources.Mob> quest = null;

		for (LivingEntity mob : living) {
			Sources.Mob name = null;
			String owner = null;
			double nameDistance = Double.MAX_VALUE;

			for (Tag tag : found) {
				double distance = distance(mob, tag.entity, living);

				if (distance >= 0 && tag.owner != null) {
					owner = tag.owner;
				} else if (distance >= 0 && distance < nameDistance) {
					nameDistance = distance;
					name = tag.mob;
				}
			}

			if (owner != null) {
				// The name of a slayer boss does not always say its tier, the quest in the sidebar does.
				quest = quest == null ? SkyBlock.sidebar(client).stream().map(line -> Sources.mob(line, false)).filter(m -> m != null).findFirst() : quest;
				name = quest.orElse(name);
			}

			if (name != null) {
				near.put(mob.getId(), new Near(mob, name, owner));
			}
		}
	}

	/** Squared distance when the name belongs to this mob, or -1. A name belongs to the mob closest below it. */
	private static double distance(LivingEntity mob, Entity tag, List<LivingEntity> living) {
		double distance = below(mob, tag);

		for (LivingEntity other : living) {
			double closer = distance < 0 || other == mob ? -1 : below(other, tag);

			if (closer >= 0 && closer < distance) {
				return -1;
			}
		}

		return distance;
	}

	private static double below(LivingEntity mob, Entity tag) {
		if (mob == tag) {
			return 0;
		}

		double x = mob.getX() - tag.getX();
		double z = mob.getZ() - tag.getZ();
		double y = tag.getY() - mob.getY();
		double flat = x * x + z * z;
		return tag instanceof ArmorStand && flat <= 2.25 && y >= -2.5 && y <= mob.getBbHeight() + 3 ? flat : -1;
	}

	private Optional<Sources.Mob> mobOf(Component name, String text) {
		if (tags.size() > MAX_TAGS) {
			tags.clear();
		}

		boolean purple = purple(name, text);
		return tags.computeIfAbsent(purple ? text + "\n" : text, t -> Optional.ofNullable(Sources.mob(text, purple)));
	}

	/** Whether the name after the level is dark purple. */
	private static boolean purple(Component name, String text) {
		if (!text.contains("Lv")) {
			return false;
		}

		StyledText styled = StyledText.of(name);
		int at = styled.plain().indexOf(']') + 1;

		while (at < styled.plain().length() && !Character.isLetter(styled.plain().charAt(at))) {
			at++;
		}

		return styled.colorAt(at) == PURPLE;
	}
}
