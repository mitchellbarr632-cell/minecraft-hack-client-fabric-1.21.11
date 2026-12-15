package com.personal.client.module.automation;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Eats food from your hotbar when hunger drops low, then goes back to the slot you were holding. */
public class AutoEat extends Module {
	private final NumberSetting hunger = add(new NumberSetting("Eat Below (hunger)", 14, 1, 19, 1));
	private final BoolSetting avoidBad = add(new BoolSetting("Avoid Bad Food", true));
	private final BoolSetting gapples = add(new BoolSetting("Use Golden Apples", false));

	private boolean eating;
	private int previousSlot = -1;
	private int ticks;

	public AutoEat() {
		super("Auto Eat", "Eats from the hotbar when hungry.", Category.AUTOMATION);
	}

	private boolean isGoodFood(ItemStack s) {
		if (s.isEmpty() || !s.has(DataComponents.FOOD)) {
			return false;
		}
		if (avoidBad.get() && (s.is(Items.ROTTEN_FLESH) || s.is(Items.SPIDER_EYE) || s.is(Items.POISONOUS_POTATO)
			|| s.is(Items.PUFFERFISH) || s.is(Items.CHICKEN) || s.is(Items.SUSPICIOUS_STEW))) {
			return false;
		}
		if (s.is(Items.CHORUS_FRUIT)) {
			return false;
		}
		if (!gapples.get() && (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE))) {
			return false;
		}
		return true;
	}

	@Override
	public void onDisable() {
		stopEating();
	}

	private void stopEating() {
		if (mc.options != null) {
			mc.options.keyUse.setDown(false);
		}
		if (eating && previousSlot >= 0 && mc.player != null) {
			mc.player.getInventory().setSelectedSlot(previousSlot);
		}
		eating = false;
		previousSlot = -1;
		ticks = 0;
	}

	@Override
	public void onTick() {
		if (mc.player == null) {
			return;
		}
		int food = mc.player.getFoodData().getFoodLevel();
		if (eating) {
			ticks++;
			mc.options.keyUse.setDown(true);
			if (food >= 20 || ticks > 100 || mc.screen != null
				|| (ticks > 5 && !mc.player.isUsingItem())) {
				stopEating();
			}
			return;
		}
		if (mc.screen != null || food > hunger.intValue()) {
			return;
		}
		for (int i = 0; i < 9; i++) {
			if (isGoodFood(mc.player.getInventory().getItem(i))) {
				previousSlot = mc.player.getInventory().getSelectedSlot();
				mc.player.getInventory().setSelectedSlot(i);
				eating = true;
				ticks = 0;
				return;
			}
		}
	}
}
