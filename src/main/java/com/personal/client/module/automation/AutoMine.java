package com.personal.client.module.automation;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.InvUtil;
import net.minecraft.world.item.ItemStack;

/** Holds the attack button so you keep mining whatever you are looking at. Stops before your tool breaks. */
public class AutoMine extends Module {
	private final NumberSetting minDurability = add(new NumberSetting("Stop At Durability", 10, 0, 200, 1));
	private final BoolSetting stopOnFull = add(new BoolSetting("Stop When Inventory Full", true));

	public AutoMine() {
		super("Auto Mine", "Holds left click to mine continuously.", Category.AUTOMATION);
	}

	@Override
	public void onDisable() {
		if (mc.options != null) {
			mc.options.keyAttack.setDown(false);
		}
	}


	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			mc.options.keyAttack.setDown(false);
			return;
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() <= minDurability.intValue()) {
			InvUtil.message("Auto Mine stopped: tool durability low.");
			setEnabled(false);
			return;
		}
		if (stopOnFull.get() && mc.player.getInventory().getFreeSlot() == -1) {
			InvUtil.message("Auto Mine stopped: inventory full.");
			setEnabled(false);
			return;
		}
		mc.options.keyAttack.setDown(true);
	}
}
