package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class EntityEsp extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 96, 16, 256, 1));
	private final BoolSetting players = add(new BoolSetting("Players", true));
	private final BoolSetting hostiles = add(new BoolSetting("Hostile Mobs", true));
	private final BoolSetting passives = add(new BoolSetting("Passive Mobs", false));
	private final BoolSetting items = add(new BoolSetting("Dropped Items", false));
	private final BoolSetting filled = add(new BoolSetting("Filled", false));

	public EntityEsp() {
		super("Entity ESP", "Boxes players, mobs and items through walls.", Category.ESP);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		double r2 = range.get() * range.get();
		Entity viewer = mc.getCameraEntity();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof com.personal.client.render.GhostPlayer || e == viewer || e == mc.player && viewer == mc.player || e.isInvisibleTo(mc.player) && !(e instanceof Player)) {
				continue;
			}
			if (e.distanceToSqr(mc.player) > r2) {
				continue;
			}
			int color;
			if (e instanceof Player) {
				if (!players.get()) {
					continue;
				}
				color = 0xFF4040;
			} else if (e instanceof Enemy) {
				if (!hostiles.get()) {
					continue;
				}
				color = 0xFF9A30;
			} else if (e instanceof LivingEntity) {
				if (!passives.get()) {
					continue;
				}
				color = 0x50E070;
			} else if (e instanceof ItemEntity) {
				if (!items.get()) {
					continue;
				}
				color = 0xFFE040;
			} else {
				continue;
			}
			// Interpolate between ticks so boxes do not jitter.
			double dx = e.xo + (e.getX() - e.xo) * partialTick - e.getX();
			double dy = e.yo + (e.getY() - e.yo) * partialTick - e.getY();
			double dz = e.zo + (e.getZ() - e.zo) * partialTick - e.getZ();
			AABB box = e.getBoundingBox().move(dx, dy, dz);
			if (filled.get()) {
				RenderUtil.filledBox(box, color, 50);
			}
			RenderUtil.outlineBox(box, color, 255);
		}
	}
}
