package com.personal.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public class ModeSetting extends Setting<String> {
	public final List<String> modes;

	public ModeSetting(String name, String def, String... modes) {
		super(name, def);
		this.modes = List.of(modes);
	}

	public void cycle() {
		int i = modes.indexOf(value);
		value = modes.get((i + 1) % modes.size());
	}

	public void prev() {
		int i = modes.indexOf(value);
		value = modes.get((i - 1 + modes.size()) % modes.size());
	}

	public boolean is(String mode) {
		return value.equals(mode);
	}

	@Override
	public JsonElement save() {
		return new JsonPrimitive(value);
	}

	@Override
	public void load(JsonElement element) {
		if (element.isJsonPrimitive() && modes.contains(element.getAsString())) {
			value = element.getAsString();
		}
	}
}
