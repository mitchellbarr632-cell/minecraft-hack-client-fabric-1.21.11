package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.CombatUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

/** Smashes with the mace automatically when you are falling fast onto a target under your crosshair. */
public class MaceBomber extends Module {
	private final NumberSetting minFall = add(new NumberSetting("Min Fall (blocks)", 4, 1, 40, 0.5));
	private final BoolSetting autoSwap = add(new BoolSetting("Auto Swap To Mace", true));
	private int returnSlot = -1;
	private int returnIn;

	public MaceBomber() {
		super("Mace Bomber", "Auto smash attack when falling onto a target.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (returnSlot >= 0 && --returnIn <= 0) {
			CombatUtil.select(returnSlot);
			returnSlot = -1;
		}
		if (mc.player.onGround() || mc.player.fallDistance < minFall.get()) {
			return;
		}
		if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)) {
			return;
		}
		if (!mc.player.getMainHandItem().is(Items.MACE)) {
			if (!autoSwap.get()) {
				return;
			}
			int mace = CombatUtil.findHotbar(s -> s.is(Items.MACE));
			if (mace < 0) {
				return;
			}
			if (returnSlot < 0) {
				returnSlot = mc.player.getInventory().getSelectedSlot();
				returnIn = 6;
			}
			CombatUtil.select(mace);
		}
		CombatUtil.attack(target);
	}
}
