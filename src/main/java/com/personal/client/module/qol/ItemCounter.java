package com.personal.client.module.qol;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** HUD (left side) counting handy items in your inventory. Only items you actually carry are shown. */
public class ItemCounter extends Module {
	private static final Item[] TRACKED = {
		Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL,
		Items.EXPERIENCE_BOTTLE, Items.FIREWORK_ROCKET, Items.ARROW, Items.END_CRYSTAL, Items.COBBLESTONE,
		Items.TORCH, Items.WATER_BUCKET, Items.LAVA_BUCKET, Items.COOKED_BEEF, Items.BREAD
	};

	public ItemCounter() {
		super("Item Counter", "Shows how many of your key items you carry.", Category.MISC);
	}

	private final List<String> lines = new ArrayList<>();
	private int ticks;

	@Override
	public void onTick() {
		if (mc.player == null || ticks++ % 10 != 0) {
			return;
		}
		int[] counts = new int[TRACKED.length];
		int size = mc.player.getInventory().getContainerSize();
		for (int i = 0; i < size; i++) {
			ItemStack s = mc.player.getInventory().getItem(i);
			if (s.isEmpty()) {
				continue;
			}
			for (int t = 0; t < TRACKED.length; t++) {
				if (s.is(TRACKED[t])) {
					counts[t] += s.getCount();
				}
			}
		}
		lines.clear();
		for (int t = 0; t < TRACKED.length; t++) {
			if (counts[t] > 0) {
				lines.add(TRACKED[t].getName().getString() + "  x" + counts[t]);
			}
		}
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		if (lines.isEmpty()) {
			return;
		}
		int w = 0;
		for (String s : lines) {
			w = Math.max(w, mc.font.width(s));
		}
		int h = lines.size() * 11 + 6;
		int bx = 4;
		int by = 40;
		g.fill(bx, by, bx + w + 10, by + h, 0x99000000);
		g.fill(bx, by, bx + 2, by + h, 0xFF6C8CFF);
		int ty = by + 4;
		for (String s : lines) {
			g.drawString(mc.font, s, bx + 6, ty, 0xFFE8EAF0, false);
			ty += 11;
		}
	}
}
