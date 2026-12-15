package com.personal.client.module.qol;

import com.personal.client.mixin.MinecraftAccessor;
import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;

/** Removes the delay between placing blocks / using items while holding right click. */
public class FastPlace extends Module {
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 0, 0, 4, 1));
	private boolean broken;

	public FastPlace() {
		super("Fast Place", "Place blocks faster while holding right click.", Category.QOL);
	}

	@Override
	public void onTick() {
		if (broken) {
			return;
		}
		try {
			((MinecraftAccessor) mc).personalclient$setRightClickDelay(delay.intValue());
		} catch (Throwable t) {
			broken = true;
			System.err.println("[Sus Client] Fast Place unavailable: " + t);
		}
	}
}
