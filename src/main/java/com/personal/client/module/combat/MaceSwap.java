package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.CombatUtil;
import net.minecraft.world.item.Items;

/** When you click while falling, switches to the mace in your hotbar for the hit, then switches back. */
public class MaceSwap extends Module {
	private final NumberSetting minFall = add(new NumberSetting("Min Fall (blocks)", 1.5, 0.5, 20, 0.5));
	private int returnSlot = -1;
	private int returnIn;

	public MaceSwap() {
		super("Mace Swap", "Swaps to a mace when you attack while falling.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (returnSlot >= 0) {
			if (--returnIn <= 0) {
				CombatUtil.select(returnSlot);
				returnSlot = -1;
			}
			return;
		}
		if (!mc.options.keyAttack.isDown() || mc.player.onGround() || mc.player.fallDistance < minFall.get()) {
			return;
		}
		if (mc.player.getMainHandItem().is(Items.MACE)) {
			return;
		}
		int mace = CombatUtil.findHotbar(s -> s.is(Items.MACE));
		if (mace >= 0) {
			returnSlot = mc.player.getInventory().getSelectedSlot();
			returnIn = 4;
			CombatUtil.select(mace);
		}
	}
}
