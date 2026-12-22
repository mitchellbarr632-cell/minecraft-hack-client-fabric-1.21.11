package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;

/** Narrows your field of view while on. Bind a key and hold-toggle it as you like. */
public class Zoom extends Module {
	private final NumberSetting fov = addPinned(new NumberSetting("Zoom FOV", 30, 30, 70, 1));
	private int original = -1;

	public Zoom() {
		super("Zoom", "Zooms in by lowering your field of view.", Category.MISC);
	}

	@Override
	public void onEnable() {
		original = mc.options.fov().get();
	}

	@Override
	public void onDisable() {
		if (original > 0) {
			mc.options.fov().set(original);
		}
		original = -1;
	}

	@Override
	public void onTick() {
		int want = fov.intValue();
		if (mc.options.fov().get() != want) {
			mc.options.fov().set(want);
		}
	}
}
