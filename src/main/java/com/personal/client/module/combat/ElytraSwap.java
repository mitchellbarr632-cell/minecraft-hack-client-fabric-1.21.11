package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.util.InvUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One-shot (bind a key): swaps your chestplate for an elytra, or the elytra back for a chestplate. */
public class ElytraSwap extends Module {
	public ElytraSwap() {
		super("Elytra Swap", "Swaps between chestplate and elytra. Bind a key.", Category.COMBAT);
	}

	private static boolean isChestplate(ItemStack s) {
		if (s.isEmpty() || s.is(Items.ELYTRA)) {
			return false;
		}
		var eq = s.get(DataComponents.EQUIPPABLE);
		return eq != null && eq.slot().name().equals("CHEST");
	}

	@Override
	public void onEnable() {
		setEnabled(false);
		if (mc.player == null || mc.screen != null) {
			return;
		}
		boolean wearingElytra = mc.player.getInventory().getItem(38).is(Items.ELYTRA);
		for (int i = 0; i < 36; i++) {
			ItemStack s = mc.player.getInventory().getItem(i);
			if (wearingElytra ? isChestplate(s) : s.is(Items.ELYTRA)) {
				int slot = InvUtil.menuSlot(i);
				InvUtil.click(slot, 0, ClickType.PICKUP);
				InvUtil.click(6, 0, ClickType.PICKUP);
				InvUtil.click(slot, 0, ClickType.PICKUP);
				return;
			}
		}
		InvUtil.message("Elytra Swap: nothing to swap with.");
	}
}
