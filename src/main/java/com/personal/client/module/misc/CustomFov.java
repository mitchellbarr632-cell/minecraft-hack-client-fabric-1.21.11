package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;

/** Sets your field of view to the slider value while on; your normal FOV comes back when it is off. */
public class CustomFov extends Module {
	private final NumberSetting fov = addPinned(new NumberSetting("FOV", 90, 30, 110, 1));
	private int original = -1;

	public CustomFov() {
		super("Custom FOV", "Overrides your field of view.", Category.MISC);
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
