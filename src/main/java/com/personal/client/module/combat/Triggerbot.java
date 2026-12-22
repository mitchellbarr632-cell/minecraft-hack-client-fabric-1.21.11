package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.CombatUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/** Attacks whatever the crosshair is on as soon as your weapon has recharged. */
public class Triggerbot extends Module {
	private final NumberSetting charge = add(new NumberSetting("Charge Needed", 0.95, 0.5, 1.0, 0.05));
	private final NumberSetting extraDelay = add(new NumberSetting("Extra Delay (ticks)", 0, 0, 10, 1));
	private final BoolSetting players = add(new BoolSetting("Players", true));
	private final BoolSetting mobs = add(new BoolSetting("Mobs", true));
	private final BoolSetting onlyCrits = add(new BoolSetting("Only When Falling (crit)", false));
	private int wait;

	public Triggerbot() {
		super("Triggerbot", "Attacks when your crosshair is on a target and your weapon is ready.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (wait > 0) {
			wait--;
			return;
		}
		if (!(mc.hitResult instanceof EntityHitResult hit)) {
			return;
		}
		Entity e = hit.getEntity();
		if (!(e instanceof LivingEntity) || !e.isAlive()) {
			return;
		}
		boolean isPlayer = e instanceof Player;
		if (isPlayer ? !players.get() : !mobs.get()) {
			return;
		}
		if (!CombatUtil.cooledDown(charge.get())) {
			return;
		}
		if (onlyCrits.get() && !(mc.player.fallDistance > 0.0 && !mc.player.onGround())) {
			return;
		}
		CombatUtil.attack(e);
		wait = extraDelay.intValue();
	}
}
