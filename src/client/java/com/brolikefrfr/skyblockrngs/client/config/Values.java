package com.brolikefrfr.skyblockrngs.client.config;

import java.util.Arrays;
import java.util.function.Predicate;

import com.google.gson.JsonObject;

/**
 * Values for an {@link OptionSet}. Unset options are looked up in the parent, and finally in the option's
 * default. This is what makes Global, Category and Item inheritance work.
 */
public final class Values {
	private final OptionSet set;
	private final Object[] own;
	private final Values parent;

	public Values(OptionSet set) {
		this(set, new Object[set.size()], null);
	}

	private Values(OptionSet set, Object[] own, Values parent) {
		this.set = set;
		this.own = own;
		this.parent = parent;
	}

	/** The same values (shared, not copied) layered over {@code newParent}. */
	public Values over(Values newParent) {
		return new Values(set, own, newParent);
	}

	public Values copy() {
		return new Values(set, own.clone(), parent);
	}

	/** Everything this object resolves to, except plain defaults, as one flat layer. */
	public Values flatten() {
		Values flat = new Values(set);

		for (Option option : set.all()) {
			Object value = get(option);

			if (!value.equals(option.def)) {
				flat.own[option.index] = value;
			}
		}

		return flat;
	}

	public OptionSet set() {
		return set;
	}

	public Object get(Option option) {
		for (Values v = this; v != null; v = v.parent) {
			Object value = v.own[option.index];

			if (value != null) {
				return value;
			}
		}

		return option.def;
	}

	public boolean on(Option option) {
		return (Boolean) get(option);
	}

	public float num(Option option) {
		return ((Double) get(option)).floatValue();
	}

	public int integer(Option option) {
		return (int) Math.round((Double) get(option));
	}

	public int color(Option option) {
		return (Integer) get(option);
	}

	public String str(Option option) {
		return (String) get(option);
	}

	public boolean has(Option option) {
		return own[option.index] != null;
	}

	/** Sets a value; invalid values are ignored. */
	public Values set(Option option, Object value) {
		Object valid = option.sanitise(value instanceof Integer i && option.type == Option.Type.NUMBER ? i.doubleValue() : value);

		if (valid != null) {
			own[option.index] = valid;
		}

		return this;
	}

	public void unset(Option option) {
		own[option.index] = null;
	}

	public void clear() {
		Arrays.fill(own, null);
	}

	public void copyFrom(Values other) {
		System.arraycopy(other.own, 0, own, 0, own.length);
	}

	public boolean isEmpty() {
		return count() == 0;
	}

	public int count() {
		return (int) Arrays.stream(own).filter(v -> v != null).count();
	}

	public JsonObject toJson(Predicate<Option> filter) {
		JsonObject json = new JsonObject();

		for (Option option : set.all()) {
			if (own[option.index] != null && filter.test(option)) {
				json.add(option.id, option.toJson(own[option.index]));
			}
		}

		return json;
	}

	public JsonObject toJson() {
		return toJson(option -> true);
	}

	/** Adds valid values from JSON. Unknown names and bad values are skipped. */
	public Values read(JsonObject json) {
		if (json != null) {
			json.entrySet().forEach(entry -> {
				Option option = set.byId(entry.getKey());
				Object value = option == null ? null : option.fromJson(entry.getValue());

				if (value != null) {
					own[option.index] = value;
				}
			});
		}

		return this;
	}
}
