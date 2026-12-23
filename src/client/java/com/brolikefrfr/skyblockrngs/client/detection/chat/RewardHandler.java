package com.brolikefrfr.skyblockrngs.client.detection.chat;

import com.brolikefrfr.skyblockrngs.client.detection.rewards.Reward;

/**
 * Recognises the messages of one activity. Patterns start at the beginning of the message: player chat always
 * begins with a rank, name or channel there, so nobody can fake a drop by typing or copying one.
 */
interface RewardHandler {
	/** @return the reward, or null when the message is about something else */
	Reward read(ChatMessage message);
}
