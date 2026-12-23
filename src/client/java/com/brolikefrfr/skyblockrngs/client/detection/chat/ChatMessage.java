package com.brolikefrfr.skyblockrngs.client.detection.chat;

import net.minecraft.network.chat.FormattedText;

/** @param ownName the local player's name; rewards of other players are ignored */
public record ChatMessage(StyledText text, String plain, String ownName, long time) {
	public static ChatMessage of(FormattedText message, String ownName, long time) {
		StyledText text = StyledText.of(message);
		return new ChatMessage(text, text.plain(), ownName, time);
	}
}
