package com.personal.client.gui;

import java.awt.Color;

/** Menu colours and sound settings. Saved in the config. */
public final class Theme {
	public record Preset(String name, int rgb) {
	}

	public static final Preset[] PRESETS = {
		new Preset("Pink", 0xFF4FA3),
		new Preset("Purple", 0xA970FF),
		new Preset("Blue", 0x4F9BFF),
		new Preset("Red", 0xFF4A4A),
		new Preset("Emerald", 0x3DDC97),
	};
	/** Index into PRESETS, or RAINBOW / CUSTOM. */
	public static final int RAINBOW = -1;
	public static final int CUSTOM = -2;

	public static int mode = 0;
	public static int custom = 0xFFB020;

	/** 0 = floating panels, 1 = tabs window, 2 = spotlight. */
	public static int layout = 0;
	public static final java.util.Set<String> favourites = new java.util.LinkedHashSet<>();

	public static double volume = 0.8;
	public static boolean soundOpen = true;
	public static boolean soundHover = true;
	public static boolean soundClick = true;
	public static boolean soundNotify = true;

	private Theme() {
	}

	public static int rgb() {
		if (mode == RAINBOW) {
			return Color.HSBtoRGB((System.currentTimeMillis() % 6000) / 6000f, 0.65f, 1f) & 0xFFFFFF;
		}
		if (mode == CUSTOM) {
			return custom;
		}
		return PRESETS[Math.max(0, Math.min(PRESETS.length - 1, mode))].rgb();
	}

	public static int argb() {
		return 0xFF000000 | rgb();
	}

	/** Accent colour with a given alpha (0-255). */
	public static int withAlpha(int alpha) {
		return (alpha << 24) | rgb();
	}
}
