package com.personal.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Little UI sounds for the menu, scaled by the volume slider in the Themes panel. */
public final class Sounds {
	private Sounds() {
	}

	private static void play(float pitch) {
		try {
			Minecraft.getInstance().getSoundManager()
				.play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, (float) Theme.volume));
		} catch (Throwable ignored) {
			// sounds are never worth a crash
		}
	}

	public static void open() {
		if (Theme.soundOpen) {
			play(1.3f);
		}
	}

	public static void close() {
		if (Theme.soundOpen) {
			play(0.8f);
		}
	}

	public static void hover() {
		if (Theme.soundHover) {
			play(2.0f);
		}
	}

	public static void click(boolean on) {
		if (Theme.soundClick) {
			play(on ? 1.5f : 1.0f);
		}
	}

	public static void notify_() {
		if (Theme.soundNotify) {
			play(1.8f);
		}
	}
}
