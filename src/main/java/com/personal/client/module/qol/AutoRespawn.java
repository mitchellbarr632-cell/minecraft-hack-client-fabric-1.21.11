package com.personal.client.module.qol;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import net.minecraft.client.gui.screens.DeathScreen;

/** Clicks Respawn for you as soon as the death screen appears. */
public class AutoRespawn extends Module {
	public AutoRespawn() {
		super("Auto Respawn", "Skips the death screen.", Category.MISC);
	}

	@Override
	public void onTick() {
		if (mc.player != null && mc.screen instanceof DeathScreen) {
			mc.player.respawn();
		}
	}
}
