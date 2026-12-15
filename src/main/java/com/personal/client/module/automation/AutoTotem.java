package com.personal.client.module.automation;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.InvUtil;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** Keeps a Totem of Undying in the off hand. */
public class AutoTotem extends Module {
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 4, 0, 20, 1));
	private int cooldown;

	public AutoTotem() {
		super("Auto Totem", "Moves a Totem of Undying into your off hand.", Category.AUTOMATION);
	}

	@Override
	public void onTick() {
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (mc.screen != null || mc.player == null) {
			return;
		}
		if (mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
			return;
		}
		for (int i = 0; i < 36; i++) {
			if (mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
				// Button 40 with a SWAP click swaps the clicked slot with the off hand.
				InvUtil.click(InvUtil.menuSlot(i), 40, ClickType.SWAP);
				cooldown = delay.intValue();
				return;
			}
		}
	}
}
