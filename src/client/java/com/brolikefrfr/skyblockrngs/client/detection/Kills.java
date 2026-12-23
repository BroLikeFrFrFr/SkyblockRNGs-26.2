package com.brolikefrfr.skyblockrngs.client.detection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.brolikefrfr.skyblockrngs.client.registry.MobDrops;
import com.brolikefrfr.skyblockrngs.client.registry.RngItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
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
	private static final double RANGE = 16;
	private static final int SCAN_TICKS = 4;
	/** How long after a kill its drop message may arrive. */
	private static final long RECENT = 5000;
	private static final int MAX_TAGS = 4000;
	private static final Pattern OWNER = Pattern.compile("^\\W*Spawned by: (?:\\[[^\\]]+] ?)?(?<name>\\w+)");
	private static final String NONE = "";

	/** @param owner who spawned a slayer boss, or null for any other mob */
	private record Mob(String name, String owner) {
	}

	private record Tag(Entity entity, String mob, String owner) {
	}

	private record Kill(String mob, long time) {
	}

	private final Map<Integer, Mob> near = new HashMap<>();
	private final Map<String, String> tags = new HashMap<>();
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
			scan(client);
		}

		recent.removeIf(kill -> now - kill.time > RECENT);

		for (Entity entity : client.level.entitiesForRendering()) {
			// The death animation counts up from 1, so every mob is seen exactly once.
			if (entity instanceof LivingEntity living && living.deathTime == 1 && isMob(living)) {
				Mob mob = near.remove(entity.getId());

				if (mob != null && living.distanceToSqr(client.player) <= RANGE * RANGE && (mob.owner == null || mob.owner.equals(client.getUser().getName()))) {
					recent.add(new Kill(mob.name, now));
				}
			}
		}
	}

	/** The base chance of an item from a mob that just died, or 0. */
	double chance(RngItem item, long now) {
		return recent.stream().filter(kill -> now - kill.time <= RECENT).mapToDouble(kill -> MobDrops.of(kill.mob).getOrDefault(item, 0d)).max().orElse(0);
	}

	private static boolean isMob(LivingEntity entity) {
		return !(entity instanceof LocalPlayer) && !(entity instanceof ArmorStand);
	}

	private void scan(Minecraft client) {
		List<Tag> found = new ArrayList<>();
		List<LivingEntity> living = new ArrayList<>();

		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity.distanceToSqr(client.player) > 4 * RANGE * RANGE) {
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
				} else if (!mobOf(text).isEmpty()) {
					found.add(new Tag(entity, mobOf(text), null));
				}
			}
		}

		if (found.isEmpty()) {
			return;
		}

		String quest = null;

		for (LivingEntity mob : living) {
			String name = null;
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
				quest = quest == null ? SkyBlock.sidebar(client).stream().map(MobDrops::byTag).filter(m -> m != null).findFirst().orElse(NONE) : quest;
				name = quest.isEmpty() ? name : quest;
			}

			if (name != null) {
				String master = name + " (Master Mode)";
				boolean isMaster = !MobDrops.of(master).isEmpty() && SkyBlock.sidebar(client).stream().anyMatch(line -> line.matches(".*\\(M[1-7]\\).*"));
				near.put(mob.getId(), new Mob(isMaster ? master : name, owner));
			}
		}

		near.keySet().removeIf(id -> client.level.getEntity(id) == null);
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

	private String mobOf(String text) {
		if (tags.size() > MAX_TAGS) {
			tags.clear();
		}

		return tags.computeIfAbsent(text, t -> {
			String mob = MobDrops.byTag(t);
			return mob == null ? NONE : mob;
		});
	}
}
