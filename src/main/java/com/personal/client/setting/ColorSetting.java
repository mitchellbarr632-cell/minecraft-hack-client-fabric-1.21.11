package com.personal.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.awt.Color;

/** Stores an RGB colour (no alpha). The GUI edits it with a hue slider plus a brightness slider. */
public class ColorSetting extends Setting<Integer> {
	public ColorSetting(String name, int rgb) {
		super(name, rgb & 0xFFFFFF);
	}

	public int r() {
		return (value >> 16) & 0xFF;
	}

	public int g() {
		return (value >> 8) & 0xFF;
	}

	public int b() {
		return value & 0xFF;
	}

	public float[] hsb() {
		return Color.RGBtoHSB(r(), g(), b(), null);
	}

	public void setHsb(float h, float s, float b) {
		value = Color.HSBtoRGB(h, s, b) & 0xFFFFFF;
	}

	@Override
	public JsonElement save() {
		return new JsonPrimitive(value);
	}

	@Override
	public void load(JsonElement element) {
		if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			value = element.getAsInt() & 0xFFFFFF;
		}
	}
}
