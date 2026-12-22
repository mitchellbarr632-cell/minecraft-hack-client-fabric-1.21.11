package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.CombatUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * Places end crystals on obsidian or bedrock next to the nearest player and breaks them.
 * Crystals closer to you than "Safe Distance" are never placed or broken, so you do not blow yourself up.
 */
public class AutoCrystal extends Module {
	private final NumberSetting targetRange = add(new NumberSetting("Target Range", 8, 3, 12, 1));
	private final NumberSetting reach = add(new NumberSetting("Reach", 4.5, 2, 6, 0.5));
	private final NumberSetting safe = add(new NumberSetting("Safe Distance", 4, 2, 8, 0.5));
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 2, 0, 10, 1));
	private final BoolSetting place = add(new BoolSetting("Place", true));
	private final BoolSetting breakIt = add(new BoolSetting("Break", true));
	private int cooldown;

	public AutoCrystal() {
		super("Auto Crystal", "Places and breaks end crystals near the closest player.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		Player target = CombatUtil.nearestPlayer(targetRange.get());
		if (target == null) {
			return;
		}
		double r = reach.get();
		double safeSq = safe.get() * safe.get();

		if (breakIt.get()) {
			AABB area = target.getBoundingBox().inflate(6.0);
			EndCrystal best = null;
			double bestD = Double.MAX_VALUE;
			for (Entity e : mc.level.getEntities(mc.player, area)) {
				if (e instanceof EndCrystal c && c.isAlive()
					&& c.distanceToSqr(mc.player) <= r * r && c.distanceToSqr(mc.player) >= safeSq) {
					double d = c.distanceToSqr(target);
					if (d < bestD) {
						bestD = d;
						best = c;
					}
				}
			}
			if (best != null) {
				CombatUtil.attack(best);
				cooldown = delay.intValue();
				return;
			}
		}

		if (place.get()) {
			int slot = CombatUtil.findHotbar(s -> s.is(Items.END_CRYSTAL));
			if (slot < 0) {
				return;
			}
			BlockPos tp = target.blockPosition();
			BlockPos bestPos = null;
			double bestD = Double.MAX_VALUE;
			for (int dx = -3; dx <= 3; dx++) {
				for (int dy = -2; dy <= 0; dy++) {
					for (int dz = -3; dz <= 3; dz++) {
						BlockPos base = tp.offset(dx, dy, dz);
						if (!mc.level.getBlockState(base).is(Blocks.OBSIDIAN) && !mc.level.getBlockState(base).is(Blocks.BEDROCK)) {
							continue;
						}
						BlockPos above = base.above();
						if (!mc.level.getBlockState(above).isAir() || !mc.level.getBlockState(above.above()).isAir()) {
							continue;
						}
						double dMe = mc.player.distanceToSqr(above.getX() + 0.5, above.getY(), above.getZ() + 0.5);
						if (dMe > r * r || dMe < safeSq) {
							continue;
						}
						AABB crystalBox = new AABB(above.getX(), above.getY(), above.getZ(), above.getX() + 1, above.getY() + 2, above.getZ() + 1);
						if (!mc.level.getEntities((Entity) null, crystalBox).isEmpty()) {
							continue;
						}
						double dT = target.distanceToSqr(above.getX() + 0.5, above.getY(), above.getZ() + 0.5);
						if (dT < bestD) {
							bestD = dT;
							bestPos = base;
						}
					}
				}
			}
			if (bestPos != null) {
				CombatUtil.select(slot);
				CombatUtil.useOn(bestPos, Direction.UP);
				cooldown = delay.intValue();
			}
		}
	}
}
