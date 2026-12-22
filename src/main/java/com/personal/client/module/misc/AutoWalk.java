package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;

/** Holds the forward key for you. */
public class AutoWalk extends Module {
	public AutoWalk() {
		super("Auto Walk", "Keeps walking forward.", Category.MISC);
	}

	@Override
	public void onDisable() {
		if (mc.options != null) {
			mc.options.keyUp.setDown(false);
		}
	}

	@Override
	public void onTick() {
		mc.options.keyUp.setDown(mc.screen == null);
	}
}
