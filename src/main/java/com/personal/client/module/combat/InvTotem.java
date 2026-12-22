package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.InvUtil;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** While your inventory is open, fills your off hand and one hotbar slot with Totems of Undying. */
public class InvTotem extends Module {
	private final BoolSetting offhand = add(new BoolSetting("Fill Off Hand", true));
	private final BoolSetting hotbar = add(new BoolSetting("Fill Hotbar Slot", true));
	private final NumberSetting slot = add(new NumberSetting("Hotbar Slot (1-9)", 9, 1, 9, 1));
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 2, 0, 10, 1));
	private int cooldown;

	public InvTotem() {
		super("Inv Totem", "Moves totems into your off hand and hotbar while the inventory is open.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || !(mc.screen instanceof InventoryScreen)) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		int hb = slot.intValue() - 1;
		boolean needOff = offhand.get() && !mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
		boolean needHot = hotbar.get() && !mc.player.getInventory().getItem(hb).is(Items.TOTEM_OF_UNDYING);
		if (!needOff && !needHot) {
			return;
		}
		// Look for a totem in the main inventory (not the hotbar slot we are filling).
		for (int i = 9; i < 36; i++) {
			if (mc.player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
				InvUtil.click(InvUtil.menuSlot(i), needOff ? 40 : hb, ClickType.SWAP);
				cooldown = delay.intValue();
				return;
			}
		}
	}
}
