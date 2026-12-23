package com.brolikefrfr.skyblockrngs.client.config;

import java.util.List;
import java.util.Locale;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** One setting: its identity, how it is shown in the GUI, and which values are valid. */
public final class Option {
	public enum Type { TOGGLE, NUMBER, CHOICE, COLOR, TEXT }

	private static final int MAX_TEXT = 8192;

	public final int index;
	public final String id;
	public final String page;
	public final String section;
	public final String label;
	public final String tip;
	public final Type type;
	public final Object def;
	public final double min;
	public final double max;
	public final double step;
	public final List<String> choices;
	public final boolean advanced;

	Option(int index, String id, String page, String section, String label, String tip, Type type, Object def,
			double min, double max, double step, List<String> choices, boolean advanced) {
		this.index = index;
		this.id = id;
		this.page = page;
		this.section = section;
		this.label = label;
		this.tip = tip;
		this.type = type;
		this.def = def;
		this.min = min;
		this.max = max;
		this.step = step;
		this.choices = choices;
		this.advanced = advanced;
	}

	/** Turns any value into a valid one for this option, or null when it cannot be used. */
	public Object sanitise(Object value) {
		return switch (type) {
			case TOGGLE -> value instanceof Boolean ? value : null;
			case NUMBER -> value instanceof Number n && Double.isFinite(n.doubleValue())
					? (Object) Math.max(min, Math.min(max, n.doubleValue())) : null;
			case CHOICE -> value instanceof String s ? choices.stream().filter(s::equalsIgnoreCase).findFirst().orElse(null) : null;
			case COLOR -> value instanceof Integer ? value : null;
			case TEXT -> value instanceof String s ? s.substring(0, Math.min(MAX_TEXT, s.length())) : null;
		};
	}

	public JsonElement toJson(Object value) {
		return switch (type) {
			case TOGGLE -> new JsonPrimitive((Boolean) value);
			case NUMBER -> new JsonPrimitive(Math.round((Double) value * 1000d) / 1000d);
			case COLOR -> new JsonPrimitive(String.format(Locale.ROOT, "#%08X", (Integer) value));
			case CHOICE, TEXT -> new JsonPrimitive((String) value);
		};
	}

	/** Reads a stored value, or null when the file holds something unusable. */
	public Object fromJson(JsonElement element) {
		if (element == null || !element.isJsonPrimitive()) {
			return null;
		}

		JsonPrimitive json = element.getAsJsonPrimitive();
		return sanitise(switch (type) {
			case TOGGLE -> json.isBoolean() ? json.getAsBoolean() : null;
			case NUMBER -> json.isNumber() ? (Object) json.getAsDouble() : null;
			case COLOR -> parseColor(json.getAsString());
			case CHOICE, TEXT -> json.getAsString();
		});
	}

	/** Accepts RRGGBB or AARRGGBB, with or without a leading hash. */
	public static Integer parseColor(String text) {
		String hex = text.strip().replaceFirst("^(#|0x)", "");

		if (!hex.matches("[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) {
			return null;
		}

		return (int) Long.parseLong(hex.length() == 6 ? "FF" + hex : hex, 16);
	}
}
