package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ModeSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.CombatUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Hold the mouse button and it clicks for you at a steady rate. */
public class AutoClicker extends Module {
	private final ModeSetting button = add(new ModeSetting("Button", "Left", "Left", "Right"));
	private final NumberSetting cps = add(new NumberSetting("Clicks / sec", 10, 1, 20, 1));
	private final BoolSetting cooldown = add(new BoolSetting("Respect Weapon Cooldown", true));
	private int timer;

	public AutoClicker() {
		super("Auto Clicker", "Clicks for you while you hold the mouse button.", Category.MISC);
	}

	@Override
	public String getHudInfo() {
		return button.get() + " " + cps.intValue();
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		timer++;
		int interval = Math.max(1, Math.round(20f / cps.intValue()));
		if (timer < interval) {
			return;
		}
		if (button.is("Left")) {
			if (!mc.options.keyAttack.isDown() || !(mc.hitResult instanceof EntityHitResult hit)) {
				return;
			}
			if (cooldown.get() && !CombatUtil.cooledDown(0.9)) {
				return;
			}
			CombatUtil.attack(hit.getEntity());
			timer = 0;
		} else {
			if (!mc.options.keyUse.isDown()) {
				return;
			}
			if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
				mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, bhr);
			} else {
				mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
			}
			mc.player.swing(InteractionHand.MAIN_HAND);
			timer = 0;
		}
	}
}
