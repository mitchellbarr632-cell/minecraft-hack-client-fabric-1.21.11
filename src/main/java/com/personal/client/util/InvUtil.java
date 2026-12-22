package com.personal.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;

/** Small helpers for inventory clicks and chat messages. */
public final class InvUtil {
	private InvUtil() {
	}

	/** Container slot id (in the player's own inventory screen) for an inventory index 0..35. */
	public static int menuSlot(int invIndex) {
		return invIndex < 9 ? 36 + invIndex : invIndex;
	}

	public static void click(int slotId, int button, ClickType type) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameMode == null || mc.player == null) {
			return;
		}
		mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slotId, button, type, mc.player);
	}

	public static void message(String text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.literal("[Sus Client] " + text), false);
			com.personal.client.gui.Sounds.notify_();
		}
	}
}
