package com.personal.client.module.automation;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Mines while you are away: holds attack, optionally walks forward into the tunnel, keeps the game
 * running when the window loses focus, and stops itself if anything looks unsafe.
 */
public class AfkMine extends Module {
	private final BoolSetting walk = add(new BoolSetting("Walk Forward", true));
	private final BoolSetting keepRunning = add(new BoolSetting("Run In Background", true));
	private final NumberSetting minHealth = add(new NumberSetting("Stop Below Health", 8, 1, 20, 1));
	private final NumberSetting minDurability = add(new NumberSetting("Stop At Durability", 10, 0, 200, 1));
	private final BoolSetting stopOnFull = add(new BoolSetting("Stop When Inventory Full", true));
	private final BoolSetting hazards = add(new BoolSetting("Stop At Lava / Drops", true));

	private boolean savedPause;

	public AfkMine() {
		super("AFK Mine", "Mines and walks forward on its own, with safety stops.", Category.AUTOMATION);
	}

	@Override
	public void onEnable() {
		if (keepRunning.get() && mc.options != null) {
			savedPause = mc.options.pauseOnLostFocus;
			mc.options.pauseOnLostFocus = false;
		}
	}

	@Override
	public void onDisable() {
		if (mc.options != null) {
			mc.options.keyAttack.setDown(false);
			mc.options.keyUp.setDown(false);
			if (keepRunning.get()) {
				mc.options.pauseOnLostFocus = savedPause;
			}
		}
	}

	private void stop(String why) {
		InvUtil.message("AFK Mine stopped: " + why);
		setEnabled(false);
	}

	private boolean unsafeAhead() {
		Direction d = mc.player.getDirection();
		BlockPos feet = mc.player.blockPosition();
		for (int step = 1; step <= 2; step++) {
			BlockPos ahead = feet.relative(d, step);
			for (int dy = 0; dy >= -1; dy--) {
				BlockState s = mc.level.getBlockState(ahead.offset(0, dy, 0));
				if (s.getFluidState().is(FluidTags.LAVA)) {
					return true;
				}
			}
			if (step == 1) {
				// A drop of 3 or more blocks right in front of us.
				boolean solid = false;
				for (int dy = -1; dy >= -3; dy--) {
					if (!mc.level.getBlockState(ahead.offset(0, dy, 0)).isAir()) {
						solid = true;
						break;
					}
				}
				if (!solid && mc.level.getBlockState(ahead).isAir()) {
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null) {
			return;
		}
		if (mc.screen != null) {
			mc.options.keyAttack.setDown(false);
			mc.options.keyUp.setDown(false);
			return;
		}
		if (mc.player.getHealth() <= minHealth.get().floatValue()) {
			stop("health is low.");
			return;
		}
		ItemStack held = mc.player.getMainHandItem();
		if (held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() <= minDurability.intValue()) {
			stop("tool durability low.");
			return;
		}
		if (stopOnFull.get() && mc.player.getInventory().getFreeSlot() == -1) {
			stop("inventory full.");
			return;
		}
		if (hazards.get() && unsafeAhead()) {
			stop("lava or a drop ahead.");
			return;
		}
		mc.options.keyAttack.setDown(true);
		mc.options.keyUp.setDown(walk.get());
	}
}
