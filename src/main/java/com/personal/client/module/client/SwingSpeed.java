package com.personal.client.module.client;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;

/** Changes how long your arm swing animation lasts (vanilla is 6 ticks). Lower is faster. */
public class SwingSpeed extends Module {
	private static volatile boolean on;
	private static volatile int duration = 6;

	private final NumberSetting ticks = addPinned(new NumberSetting("Swing Ticks", 3, 1, 12, 1));

	public SwingSpeed() {
		super("Swing Speed", "Faster or slower arm swing.", Category.CLIENT);
	}

	public static boolean isOn() {
		return on;
	}

	public static int duration() {
		return duration;
	}

	@Override
	public void onEnable() {
		on = true;
		duration = ticks.intValue();
	}

	@Override
	public void onDisable() {
		on = false;
	}

	@Override
	public void onTick() {
		duration = ticks.intValue();
	}
}
