package com.brolikefrfr.skyblockrngs.client.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** An ordered group of options. The GUI, JSON files and presets are all driven by these definitions. */
public final class OptionSet {
	private final List<Option> options = new ArrayList<>();
	private final Map<String, Option> byId = new HashMap<>();
	private String page = "";
	private String section = "";
	private boolean advanced;

	/** Following options belong to this page and section. */
	OptionSet at(String newPage, String newSection) {
		page = newPage;
		section = newSection;
		advanced = false;
		return this;
	}

	OptionSet advanced() {
		advanced = true;
		return this;
	}

	Option toggle(String id, String label, boolean def, String tip) {
		return add(id, label, tip, Option.Type.TOGGLE, def, 0, 1, 1, List.of());
	}

	Option num(String id, String label, double def, double min, double max, double step, String tip) {
		return add(id, label, tip, Option.Type.NUMBER, def, min, max, step, List.of());
	}

	Option choice(String id, String label, String def, List<String> choices, String tip) {
		return add(id, label, tip, Option.Type.CHOICE, def, 0, 0, 0, choices);
	}

	Option color(String id, String label, int def, String tip) {
		return add(id, label, tip, Option.Type.COLOR, def, 0, 0, 0, List.of());
	}

	Option text(String id, String label, String def, String tip) {
		return add(id, label, tip, Option.Type.TEXT, def, 0, 0, 0, List.of());
	}

	private Option add(String id, String label, String tip, Option.Type type, Object def, double min, double max, double step, List<String> choices) {
		Option option = new Option(options.size(), id, page, section, label, tip, type, def, min, max, step, choices, advanced);

		if (byId.put(id, option) != null) {
			throw new IllegalStateException("Duplicate option " + id);
		}

		options.add(option);
		return option;
	}

	public List<Option> all() {
		return options;
	}

	public Option byId(String id) {
		return byId.get(id);
	}

	public int size() {
		return options.size();
	}
}
