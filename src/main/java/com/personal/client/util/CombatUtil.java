package com.personal.client.util;

import com.personal.client.render.GhostPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Shared helpers for the combat modules. */
public final class CombatUtil {
	private CombatUtil() {
	}

	/** Hotbar slot (0-8) holding a matching item, or -1. */
	public static int findHotbar(Predicate<ItemStack> test) {
		Minecraft mc = Minecraft.getInstance();
		for (int i = 0; i < 9; i++) {
			if (test.test(mc.player.getInventory().getItem(i))) {
				return i;
			}
		}
		return -1;
	}

	public static void select(int slot) {
		Minecraft mc = Minecraft.getInstance();
		if (slot >= 0 && slot < 9 && mc.player.getInventory().getSelectedSlot() != slot) {
			mc.player.getInventory().setSelectedSlot(slot);
		}
	}

	public static void attack(Entity target) {
		Minecraft mc = Minecraft.getInstance();
		mc.gameMode.attack(mc.player, target);
		mc.player.swing(InteractionHand.MAIN_HAND);
	}

	/** Right-clicks a block face with the item in the selected slot. */
	public static void useOn(BlockPos pos, Direction face) {
		Minecraft mc = Minecraft.getInstance();
		Vec3 hit = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, pos, false));
		mc.player.swing(InteractionHand.MAIN_HAND);
	}

	/** Nearest other player (not you, not the Freecam body copy, not a spectator) within range. */
	public static Player nearestPlayer(double range) {
		Minecraft mc = Minecraft.getInstance();
		Player best = null;
		double bestD = range * range;
		for (Player p : mc.level.players()) {
			if (p == mc.player || p instanceof GhostPlayer || !p.isAlive() || p.isSpectator()) {
				continue;
			}
			double d = p.distanceToSqr(mc.player);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		return best;
	}

	/** True when the attack cooldown is (nearly) full. */
	public static boolean cooledDown(double fraction) {
		return Minecraft.getInstance().player.getAttackStrengthScale(0.5f) >= fraction;
	}
}
