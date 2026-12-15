package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Draws where a bow, crossbow, trident, pearl, snowball, egg or potion will land. */
public class Trajectories extends Module {
	private final BoolSetting targets = add(new BoolSetting("Highlight Targets", true));

	public Trajectories() {
		super("Trajectories", "Shows the flight path of what you are holding.", Category.VISUAL);
	}

	/** speed, gravity for the held item; null when it is not a throwable. */
	private double[] physics(ItemStack s) {
		if (s.is(Items.BOW)) {
			if (mc.player.isUsingItem() && mc.player.getUseItem().is(Items.BOW)) {
				float f = mc.player.getTicksUsingItem() / 20.0f;
				f = (f * f + f * 2.0f) / 3.0f;
				if (f > 1.0f) {
					f = 1.0f;
				}
				return new double[]{f * 3.0, 0.05};
			}
			return new double[]{3.0, 0.05};
		}
		if (s.is(Items.CROSSBOW)) {
			return new double[]{3.15, 0.05};
		}
		if (s.is(Items.TRIDENT)) {
			return new double[]{2.5, 0.05};
		}
		if (s.is(Items.ENDER_PEARL) || s.is(Items.SNOWBALL) || s.is(Items.EGG)) {
			return new double[]{1.5, 0.03};
		}
		if (s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION)) {
			return new double[]{0.5, 0.05};
		}
		if (s.is(Items.EXPERIENCE_BOTTLE)) {
			return new double[]{0.7, 0.07};
		}
		return null;
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		double[] ph = physics(mc.player.getMainHandItem());
		if (ph == null) {
			ph = physics(mc.player.getOffhandItem());
		}
		if (ph == null || ph[0] <= 0.2) {
			return;
		}
		candidates.clear();
		if (targets.get()) {
			double lim = 80.0 * 80.0;
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e != mc.player && e instanceof LivingEntity && !e.isSpectator() && e.distanceToSqr(mc.player) < lim) {
					candidates.add(e);
				}
			}
		}
		Vec3 pos = mc.player.getEyePosition(partialTick).subtract(0, 0.1, 0);
		Vec3 vel = mc.player.getViewVector(partialTick).scale(ph[0]);
		double gravity = ph[1];
		int minY = mc.level.getMinY();

		for (int i = 0; i < 200; i++) {
			Vec3 next = pos.add(vel);
			BlockHitResult hit = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, mc.player));
			Vec3 end = next;
			boolean blocked = hit.getType() != HitResult.Type.MISS;
			if (blocked) {
				end = hit.getLocation();
			}
			if (targets.get()) {
				Entity target = firstEntityOnSegment(pos, end);
				if (target != null) {
					RenderUtil.outlineBox(target.getBoundingBox().inflate(0.05), 0xFF3B3B, 255);
					RenderUtil.filledBox(target.getBoundingBox(), 0xFF3B3B, 60);
					segment(pos, end);
					return;
				}
			}
			segment(pos, end);
			if (blocked) {
				AABB landing = new AABB(end, end).inflate(0.25);
				RenderUtil.outlineBox(landing, 0xFFE14D, 255);
				return;
			}
			pos = next;
			boolean inWater = !mc.level.getFluidState(net.minecraft.core.BlockPos.containing(pos)).isEmpty();
			vel = vel.scale(inWater ? 0.6 : 0.99).subtract(0, gravity, 0);
			if (pos.y < minY) {
				return;
			}
		}
	}

	private final java.util.List<Entity> candidates = new java.util.ArrayList<>();

	private void segment(Vec3 a, Vec3 b) {
		Vec3 mid = a.add(b).scale(0.5);
		RenderUtil.filledBox(new AABB(mid, mid).inflate(0.03), 0x55FF55, 255);
	}

	private Entity firstEntityOnSegment(Vec3 a, Vec3 b) {
		Entity best = null;
		double bestDist = Double.MAX_VALUE;
		for (Entity e : candidates) {
			Optional<Vec3> hit = e.getBoundingBox().inflate(0.3).clip(a, b);
			if (hit.isPresent()) {
				double d = hit.get().distanceToSqr(a);
				if (d < bestDist) {
					bestDist = d;
					best = e;
				}
			}
		}
		return best;
	}
}
