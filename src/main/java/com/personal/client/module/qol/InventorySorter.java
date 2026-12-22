package com.personal.client.module.qol;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.util.InvUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;

/**
 * One-shot: turn it on (or press its keybind) and it merges partial stacks and sorts the main
 * inventory alphabetically, one swap per tick, then switches itself off. The hotbar is left alone.
 */
public class InventorySorter extends Module {
	private static final int FIRST = 9;
	private static final int LAST = 35;
	private int ticks;

	public InventorySorter() {
		super("Inventory Sorter", "Merges and sorts your inventory. Bind a key to it.", Category.MISC);
	}

	@Override
	public void onEnable() {
		ticks = 0;
	}

	private ItemStack at(int i) {
		return mc.player.getInventory().getItem(i);
	}

	private String key(int i) {
		ItemStack s = at(i);
		return s.isEmpty() ? "￿" : BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
	}

	private void finish() {
		InvUtil.message("Inventory sorted.");
		setEnabled(false);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (++ticks > 300) {
			finish();
			return;
		}
		// Merge partial stacks.
		for (int i = FIRST; i <= LAST; i++) {
			ItemStack a = at(i);
			if (a.isEmpty() || a.getCount() >= a.getMaxStackSize()) {
				continue;
			}
			for (int j = i + 1; j <= LAST; j++) {
				ItemStack b = at(j);
				if (!b.isEmpty() && ItemStack.isSameItemSameComponents(a, b)) {
					InvUtil.click(j, 0, ClickType.PICKUP);
					InvUtil.click(i, 0, ClickType.PICKUP);
					if (!mc.player.containerMenu.getCarried().isEmpty()) {
						InvUtil.click(j, 0, ClickType.PICKUP);
					}
					return;
				}
			}
		}
		// Selection sort: one swap per tick.
		for (int i = FIRST; i <= LAST; i++) {
			int best = i;
			String bestKey = key(i);
			for (int j = i + 1; j <= LAST; j++) {
				String k = key(j);
				if (k.compareTo(bestKey) < 0) {
					best = j;
					bestKey = k;
				}
			}
			if (best != i) {
				InvUtil.click(best, 0, ClickType.PICKUP);
				InvUtil.click(i, 0, ClickType.PICKUP);
				InvUtil.click(best, 0, ClickType.PICKUP);
				return;
			}
		}
		finish();
	}
}
