package com.brolikefrfr.skyblockrngs.client.detection;

import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Whether the player is in SkyBlock right now. Checked only when a message arrives. */
public final class SkyBlock {
	private SkyBlock() {
	}

	public static boolean active() {
		Minecraft client = Minecraft.getInstance();
		ServerData server = client.getCurrentServer();
		return server != null && isHypixel(server.ip) && client.level != null && isSkyBlockTitle(sidebarTitle(client));
	}

	private static String sidebarTitle(Minecraft client) {
		Objective sidebar = client.level.getScoreboard().getDisplayObjective(DisplaySlot.SIDEBAR);
		return sidebar == null ? "" : sidebar.getDisplayName().getString();
	}

	/** The lines of the sidebar without colours. */
	static List<String> sidebar(Minecraft client) {
		Scoreboard scoreboard = client.level.getScoreboard();
		Objective sidebar = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
		return sidebar == null ? List.of() : scoreboard.listPlayerScores(sidebar).stream()
				.map(entry -> PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()), entry.ownerName()).getString().replaceAll("\u00A7.", "")).toList();
	}

	static boolean isSkyBlockTitle(String title) {
		return title.replaceAll("\u00A7.", "").toUpperCase(Locale.ROOT).contains("SKYBLOCK");
	}

	static boolean isHypixel(String address) {
		String host = address.toLowerCase(Locale.ROOT).replaceFirst(":\\d+$", "").replaceFirst("\\.$", "");
		return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
	}
}
