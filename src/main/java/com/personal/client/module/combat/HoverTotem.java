package com.personal.client.module.combat;

import com.personal.client.mixin.AbstractContainerScreenAccessor;
import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

/** Hover over a totem in your inventory and it jumps into your off hand (or your chosen hotbar slot if the off hand has one). */
public class HoverTotem extends Module {
	private final NumberSetting hotbarSlot = add(new NumberSetting("Hotbar Slot (1-9)", 9, 1, 9, 1));
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 2, 0, 10, 1));
	private int cooldown;
	private boolean broken;

	public HoverTotem() {
		super("Hover Totem", "Hover a totem in the inventory to equip it.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (broken || mc.player == null || mc.gameMode == null || !(mc.screen instanceof AbstractContainerScreen<?> screen)) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		Slot hovered;
		try {
			hovered = ((AbstractContainerScreenAccessor) screen).personalclient$getHoveredSlot();
		} catch (Throwable t) {
			broken = true;
			System.err.println("[Sus Client] Hover Totem unavailable: " + t);
			return;
		}
		if (hovered == null || !hovered.getItem().is(Items.TOTEM_OF_UNDYING)) {
			return;
		}
		// Only act on slots of your own inventory.
		if (hovered.container != mc.player.getInventory()) {
			return;
		}
		int button = mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? hotbarSlot.intValue() - 1 : 40;
		mc.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, hovered.index, button, ClickType.SWAP, mc.player);
		cooldown = delay.intValue();
	}
}
