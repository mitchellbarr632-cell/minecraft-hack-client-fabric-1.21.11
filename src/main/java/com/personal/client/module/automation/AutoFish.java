package com.personal.client.module.automation;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Items;

/**
 * Hold a fishing rod. Casts, watches the bobber for the sudden dip of a bite, reels in, then recasts.
 * Best effort: it works from how far the bobber drops in one tick.
 */
public class AutoFish extends Module {
	private final NumberSetting sensitivity = add(new NumberSetting("Bite Drop", 0.12, 0.03, 0.5, 0.01));
	private final NumberSetting recast = add(new NumberSetting("Recast Delay (ticks)", 20, 5, 100, 1));

	private int timer;
	private double lastY = Double.NaN;

	public AutoFish() {
		super("Auto Fish", "Reels in and recasts automatically while holding a rod.", Category.AUTOMATION);
	}

	@Override
	public void onEnable() {
		timer = 0;
		lastY = Double.NaN;
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		if (!mc.player.getMainHandItem().is(Items.FISHING_ROD)) {
			lastY = Double.NaN;
			return;
		}
		if (timer > 0) {
			timer--;
			return;
		}
		FishingHook hook = mc.player.fishing;
		if (hook == null) {
			lastY = Double.NaN;
			mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			mc.player.swing(InteractionHand.MAIN_HAND);
			timer = recast.intValue();
			return;
		}
		double y = hook.getY();
		boolean bite = hook.tickCount > 30 && !Double.isNaN(lastY) && (lastY - y) > sensitivity.get();
		lastY = y;
		if (bite) {
			mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			mc.player.swing(InteractionHand.MAIN_HAND);
			lastY = Double.NaN;
			timer = recast.intValue();
		}
	}
}
