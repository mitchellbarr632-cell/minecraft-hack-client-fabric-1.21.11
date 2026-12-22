package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Full brightness using a client-side-only Night Vision effect. The server is never told about it,
 * so it does not change gameplay and is removed when the module is switched off.
 */
public class Fullbright extends Module {
	private boolean applied;

	public Fullbright() {
		super("Fullbright", "Everything is lit, even in caves and at night.", Category.RENDER);
	}

	@Override
	public void onTick() {
		if (mc.player == null) {
			return;
		}
		// Night vision flickers when under 10 seconds left, so keep topping it up well before that.
		MobEffectInstance current = mc.player.getEffect(MobEffects.NIGHT_VISION);
		if (current == null || current.getDuration() < 600) {
			mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false));
			applied = true;
		}
	}

	@Override
	public void onDisable() {
		if (applied && mc.player != null) {
			mc.player.removeEffect(MobEffects.NIGHT_VISION);
		}
		applied = false;
	}
}
