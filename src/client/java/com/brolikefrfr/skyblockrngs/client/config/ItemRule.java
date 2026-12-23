package com.brolikefrfr.skyblockrngs.client.config;

import com.google.gson.JsonObject;

/** Everything the player changed for one item. */
public final class ItemRule {
	/** True or false when the player chose, null to follow the filters. */
	public Boolean enabled;
	public boolean favourite;
	/** Replaces the active preset for this item, or null. */
	public String preset;
	/** Lowest price in coins, 0 for none. */
	public double minValue;
	public final Values style;

	public ItemRule() {
		this(new Values(StyleOptions.SET));
	}

	private ItemRule(Values style) {
		this.style = style;
	}

	public boolean isEmpty() {
		return enabled == null && !favourite && preset == null && minValue <= 0 && style.isEmpty();
	}

	JsonObject toJson() {
		JsonObject json = new JsonObject();

		if (enabled != null) {
			json.addProperty("enabled", enabled);
		}

		if (favourite) {
			json.addProperty("favourite", true);
		}

		if (preset != null) {
			json.addProperty("preset", preset);
		}

		if (minValue > 0) {
			json.addProperty("minValue", minValue);
		}

		if (!style.isEmpty()) {
			json.add("style", style.toJson());
		}

		return json;
	}

	static ItemRule fromJson(JsonObject json) {
		ItemRule rule = new ItemRule();

		try {
			rule.enabled = json.has("enabled") ? json.get("enabled").getAsBoolean() : null;
			rule.favourite = json.has("favourite") && json.get("favourite").getAsBoolean();
			rule.preset = json.has("preset") ? json.get("preset").getAsString() : null;
			rule.minValue = json.has("minValue") ? Math.max(0, json.get("minValue").getAsDouble()) : 0;

			if (json.has("style")) {
				rule.style.read(json.getAsJsonObject("style"));
			}
		} catch (RuntimeException e) {
			return rule;
		}

		return rule;
	}
}
