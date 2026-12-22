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
import net.minecraft.world.phys.Vec3;

/** Boxes hostile mobs, passive mobs and dropped items through walls. */
public class MobEsp extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 64, 16, 192, 8));
	private final BoolSetting hostiles = add(new BoolSetting("Hostile", true));
	private final BoolSetting passives = add(new BoolSetting("Passive", false));
	private final BoolSetting items = add(new BoolSetting("Dropped Items", false));
	private final BoolSetting filled = add(new BoolSetting("Filled", false));

	public MobEsp() {
		super("Mob ESP", "Boxes mobs and dropped items through walls.", Category.RENDER);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		double r2 = range.get() * range.get();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || e instanceof Player || e.distanceToSqr(mc.player) > r2) {
				continue;
			}
			int col;
			if (e instanceof Enemy) {
				if (!hostiles.get()) {
					continue;
				}
				col = 0xFF4040;
			} else if (e instanceof LivingEntity) {
				if (!passives.get()) {
					continue;
				}
				col = 0x66E066;
			} else if (e instanceof ItemEntity) {
				if (!items.get()) {
					continue;
				}
				col = 0xFFD84D;
			} else {
				continue;
			}
			Vec3 at = e.getPosition(partialTick);
			AABB box = e.getBoundingBox().move(at.x - e.getX(), at.y - e.getY(), at.z - e.getZ());
			if (filled.get()) {
				RenderUtil.filledBox(box, col, 50);
			}
			RenderUtil.outlineBox(box, col, 255);
		}
	}
}
