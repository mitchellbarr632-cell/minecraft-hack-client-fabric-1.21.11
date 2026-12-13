package com.personal.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
	public final double min;
	public final double max;
	public final double step;

	public NumberSetting(String name, double def, double min, double max, double step) {
		super(name, def);
		this.min = min;
		this.max = max;
		this.step = step;
	}

	public int intValue() {
		return (int) Math.round(value);
	}

	public float floatValue() {
		return value.floatValue();
	}

	@Override
	public void set(Double v) {
		double clamped = Math.max(min, Math.min(max, v));
		if (step > 0) {
			clamped = Math.round(clamped / step) * step;
			clamped = Math.max(min, Math.min(max, clamped));
		}
		value = clamped;
	}

	@Override
	public JsonElement save() {
		return new JsonPrimitive(value);
	}

	@Override
	public void load(JsonElement element) {
		if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			set(element.getAsDouble());
		}
	}
}
