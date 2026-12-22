package com.personal.client.module.qol;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.ModeSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.world.InteractionHand;

/** Does a tiny action every few seconds so you are not marked as idle. */
public class AntiAfk extends Module {
	private final ModeSetting mode = add(new ModeSetting("Action", "Swing", "Swing", "Jump", "Look", "Walk"));
	private final NumberSetting interval = add(new NumberSetting("Interval (sec)", 20, 3, 120, 1));

	private int timer;
	private int releaseIn;
	private boolean flip;

	public AntiAfk() {
		super("Anti AFK", "Small periodic action to avoid idle kicks.", Category.MISC);
	}

	@Override
	public void onEnable() {
		timer = 0;
	}

	@Override
	public void onDisable() {
		if (mc.options != null) {
			mc.options.keyJump.setDown(false);
			mc.options.keyLeft.setDown(false);
			mc.options.keyRight.setDown(false);
		}
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (releaseIn > 0 && --releaseIn == 0) {
			mc.options.keyJump.setDown(false);
			mc.options.keyLeft.setDown(false);
			mc.options.keyRight.setDown(false);
		}
		if (++timer < interval.intValue() * 20) {
			return;
		}
		timer = 0;
		flip = !flip;
		if (mode.is("Swing")) {
			mc.player.swing(InteractionHand.MAIN_HAND);
		} else if (mode.is("Jump")) {
			mc.options.keyJump.setDown(true);
			releaseIn = 2;
		} else if (mode.is("Look")) {
			mc.player.setYRot(mc.player.getYRot() + (flip ? 8f : -8f));
		} else {
			if (flip) {
				mc.options.keyLeft.setDown(true);
			} else {
				mc.options.keyRight.setDown(true);
			}
			releaseIn = 6;
		}
	}

	@Override
	public String getHudInfo() {
		return mode.get();
	}
}
