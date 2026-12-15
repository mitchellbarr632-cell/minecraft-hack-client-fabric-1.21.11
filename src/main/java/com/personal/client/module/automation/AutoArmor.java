package com.personal.client.module.automation;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.InvUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/** Puts armour from your inventory into any empty armour slot. */
public class AutoArmor extends Module {
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 5, 0, 20, 1));
	private int cooldown;

	public AutoArmor() {
		super("Auto Armor", "Equips armour pieces into empty armour slots.", Category.AUTOMATION);
	}

	/** 0 head, 1 chest, 2 legs, 3 feet, or -1 if the stack is not armour. */
	private static int armorIndex(ItemStack stack) {
		if (stack.isEmpty()) {
			return -1;
		}
		var eq = stack.get(DataComponents.EQUIPPABLE);
		if (eq == null) {
			return -1;
		}
		String slot = eq.slot().name();
		return switch (slot) {
			case "HEAD" -> 0;
			case "CHEST" -> 1;
			case "LEGS" -> 2;
			case "FEET" -> 3;
			default -> -1;
		};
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
		// Inventory index 36..39 are feet, legs, chest, head.
		boolean[] empty = new boolean[4];
		empty[0] = mc.player.getInventory().getItem(39).isEmpty();
		empty[1] = mc.player.getInventory().getItem(38).isEmpty();
		empty[2] = mc.player.getInventory().getItem(37).isEmpty();
		empty[3] = mc.player.getInventory().getItem(36).isEmpty();
		for (int i = 0; i < 36; i++) {
			int idx = armorIndex(mc.player.getInventory().getItem(i));
			if (idx >= 0 && empty[idx]) {
				InvUtil.click(InvUtil.menuSlot(i), 0, ClickType.QUICK_MOVE);
				cooldown = delay.intValue();
				return;
			}
		}
	}
}
