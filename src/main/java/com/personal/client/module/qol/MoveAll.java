package com.personal.client.module.qol;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * While a chest, barrel, shulker, hopper or dispenser is open:
 *   X = take everything out into your inventory,   C = put everything in from your inventory.
 */
public class MoveAll extends Module {
	private final NumberSetting perTick = add(new NumberSetting("Moves Per Tick", 3, 1, 10, 1));
	private final Deque<Integer> queue = new ArrayDeque<>();
	private boolean xWas;
	private boolean cWas;

	public MoveAll() {
		super("Move All", "In containers: X takes all, C puts all.", Category.MISC);
	}

	@Override
	public void onDisable() {
		queue.clear();
	}

	private static boolean supported(AbstractContainerMenu m) {
		return m instanceof ChestMenu || m instanceof ShulkerBoxMenu || m instanceof HopperMenu || m instanceof DispenserMenu;
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.gameMode == null || !(mc.screen instanceof AbstractContainerScreen<?> screen)) {
			queue.clear();
			xWas = true;
			cWas = true;
			return;
		}
		AbstractContainerMenu menu = screen.getMenu();
		if (!supported(menu)) {
			queue.clear();
			return;
		}
		long w = GLFW.glfwGetCurrentContext();
		boolean x = w != 0L && GLFW.glfwGetKey(w, GLFW.GLFW_KEY_X) == GLFW.GLFW_PRESS;
		boolean c = w != 0L && GLFW.glfwGetKey(w, GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
		if ((x && !xWas) || (c && !cWas)) {
			boolean takeOut = x && !xWas;
			queue.clear();
			for (Slot slot : menu.slots) {
				boolean inPlayerInv = slot.container == mc.player.getInventory();
				if (slot.hasItem() && inPlayerInv != takeOut) {
					queue.add(slot.index);
				}
			}
		}
		xWas = x;
		cWas = c;
		for (int n = 0; n < perTick.intValue() && !queue.isEmpty(); n++) {
			int idx = queue.poll();
			mc.gameMode.handleInventoryMouseClick(menu.containerId, idx, 0, ClickType.QUICK_MOVE, mc.player);
		}
	}
}
