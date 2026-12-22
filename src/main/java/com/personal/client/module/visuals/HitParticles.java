package com.personal.client.module.visuals;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.ModeSetting;
import com.personal.client.setting.NumberSetting;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;

/** Bursts of particles where you hit something. */
public class HitParticles extends Module {
	private final ModeSetting type = add(new ModeSetting("Particle", "Crit", "Crit", "Heart", "Flame", "Totem", "Smoke"));
	private final NumberSetting amount = add(new NumberSetting("Amount", 12, 1, 40, 1));

	public HitParticles() {
		super("Hit Particles", "Extra particles when you hit an entity.", Category.VISUALS);
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (isEnabled() && world.isClientSide() && player == mc.player) {
				burst(entity);
			}
			return InteractionResult.PASS;
		});
	}

	private ParticleOptions particle() {
		return switch (type.get()) {
			case "Heart" -> ParticleTypes.HEART;
			case "Flame" -> ParticleTypes.FLAME;
			case "Totem" -> ParticleTypes.TOTEM_OF_UNDYING;
			case "Smoke" -> ParticleTypes.LARGE_SMOKE;
			default -> ParticleTypes.CRIT;
		};
	}

	private void burst(Entity e) {
		if (mc.level == null) {
			return;
		}
		ParticleOptions p = particle();
		double h = e.getBbHeight();
		for (int i = 0; i < amount.intValue(); i++) {
			double dx = (Math.random() - 0.5) * 0.8;
			double dy = Math.random() * 0.6;
			double dz = (Math.random() - 0.5) * 0.8;
			mc.level.addParticle(p, e.getX() + dx, e.getY() + h * 0.5 + dy * 0.5, e.getZ() + dz, dx, dy * 0.5, dz);
		}
	}
}
