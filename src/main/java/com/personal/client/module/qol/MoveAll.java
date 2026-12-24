package com.personal.client.module.qol;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import com.personal.client.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Only the kind of item you are hovering over is moved or dropped (hover a diamond, press X: all diamonds move).
 * While a chest, barrel, shulker, hopper or dispenser is open:
 *   X = take everything out into your inventory,   C = put everything in from your inventory,
 *   Z = drop everything in your inventory (also works in the plain inventory screen).
 */
public class MoveAll extends Module {
	private final NumberSetting perTick = add(new NumberSetting("Moves Per Tick", 3, 1, 10, 1));
	private final Deque<Integer> queue = new ArrayDeque<>();
	private boolean xWas;
	private boolean cWas;
	private boolean zWas;
	private boolean dropping;

	public MoveAll() {
		super("Move All", "Hover an item: X takes all of that item, C puts all in, Z drops all of it (from the chest if you hover one in it).", Category.MISC);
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
			zWas = true;
			return;
		}
		AbstractContainerMenu menu = screen.getMenu();
		if (!supported(menu) && !(menu instanceof InventoryMenu)) {
			queue.clear();
			return;
		}
		long w = GLFW.glfwGetCurrentContext();
		boolean z = w != 0L && GLFW.glfwGetKey(w, GLFW.GLFW_KEY_Z) == GLFW.GLFW_PRESS;
		if (z && !zWas) {
			queue.clear();
			dropping = true;
			ItemStack target = hoveredStack(screen);
			Slot hovered = ((AbstractContainerScreenAccessor) screen).personalclient$getHoveredSlot();
			// hovering something inside the chest drops that item from the chest; otherwise from your inventory
			boolean fromChest = hovered != null && hovered.container != mc.player.getInventory();
			for (Slot slot : menu.slots) {
				boolean mine = slot.container == mc.player.getInventory();
				// your own: main inventory + hotbar only (not armor or offhand)
				boolean eligible = fromChest ? !mine : (mine && slot.getContainerSlot() < 36);
				if (!target.isEmpty() && slot.hasItem() && ItemStack.isSameItem(slot.getItem(), target) && eligible) {
					queue.add(slot.index);
				}
			}
		}
		zWas = z;
		if (!supported(menu)) {
			runQueue(menu);
			return;
		}
		boolean x = w != 0L && GLFW.glfwGetKey(w, GLFW.GLFW_KEY_X) == GLFW.GLFW_PRESS;
		boolean c = w != 0L && GLFW.glfwGetKey(w, GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
		if ((x && !xWas) || (c && !cWas)) {
			boolean takeOut = x && !xWas;
			queue.clear();
			dropping = false;
			ItemStack target = hoveredStack(screen);
			for (Slot slot : menu.slots) {
				boolean inPlayerInv = slot.container == mc.player.getInventory();
				if (!target.isEmpty() && slot.hasItem() && ItemStack.isSameItem(slot.getItem(), target) && inPlayerInv != takeOut) {
					queue.add(slot.index);
				}
			}
		}
		xWas = x;
		cWas = c;
		runQueue(menu);
	}

	/** The item under the mouse, or an empty stack when the mouse is not over an item. */
	private static ItemStack hoveredStack(AbstractContainerScreen<?> screen) {
		Slot hovered = ((AbstractContainerScreenAccessor) screen).personalclient$getHoveredSlot();
		return hovered != null && hovered.hasItem() ? hovered.getItem().copy() : ItemStack.EMPTY;
	}

	private void runQueue(AbstractContainerMenu menu) {
		for (int n = 0; n < perTick.intValue() && !queue.isEmpty(); n++) {
			int idx = queue.poll();
			if (dropping) {
				// THROW with button 1 drops the whole stack
				mc.gameMode.handleInventoryMouseClick(menu.containerId, idx, 1, ClickType.THROW, mc.player);
			} else {
				mc.gameMode.handleInventoryMouseClick(menu.containerId, idx, 0, ClickType.QUICK_MOVE, mc.player);
			}
		}
	}
}
