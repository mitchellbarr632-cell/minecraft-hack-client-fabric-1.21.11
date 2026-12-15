package com.personal.client.module.automation;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Places a block under your feet whenever there is air there, so you can walk out over gaps. */
public class AutoBridge extends Module {
	private final BoolSetting autoSelect = add(new BoolSetting("Auto Select Block", true));
	private final BoolSetting lookAhead = add(new BoolSetting("Place Ahead Of Movement", true));
	private final BoolSetting swing = add(new BoolSetting("Swing Arm", true));

	public AutoBridge() {
		super("Auto Bridge", "Places blocks under you as you walk over gaps.", Category.AUTOMATION);
	}

	private static boolean usable(ItemStack s) {
		if (s.isEmpty() || !(s.getItem() instanceof BlockItem bi)) {
			return false;
		}
		return !(bi.getBlock() instanceof EntityBlock) && bi.getBlock() != Blocks.TNT;
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		if (!usable(mc.player.getMainHandItem())) {
			if (!autoSelect.get()) {
				return;
			}
			boolean found = false;
			for (int i = 0; i < 9; i++) {
				if (usable(mc.player.getInventory().getItem(i))) {
					mc.player.getInventory().setSelectedSlot(i);
					found = true;
					break;
				}
			}
			if (!found) {
				return;
			}
		}
		BlockPos below = mc.player.blockPosition().below();
		if (tryPlace(below)) {
			return;
		}
		if (lookAhead.get()) {
			Vec3 v = mc.player.getDeltaMovement();
			if (v.horizontalDistanceSqr() > 0.0025) {
				Vec3 p = mc.player.position();
				BlockPos ahead = BlockPos.containing(p.x + v.x * 3.0, p.y - 1.0, p.z + v.z * 3.0);
				if (!ahead.equals(below)) {
					tryPlace(ahead);
				}
			}
		}
	}

	private boolean tryPlace(BlockPos target) {
		BlockState ts = mc.level.getBlockState(target);
		if (!ts.isAir() && !ts.canBeReplaced()) {
			return false;
		}
		for (Direction d : Direction.values()) {
			BlockPos neighbor = target.relative(d);
			BlockState ns = mc.level.getBlockState(neighbor);
			if (ns.isAir() || ns.canBeReplaced() || !ns.getFluidState().isEmpty()) {
				continue;
			}
			Direction face = d.getOpposite();
			Vec3 hitPos = Vec3.atCenterOf(neighbor).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
			BlockHitResult hit = new BlockHitResult(hitPos, face, neighbor, false);
			mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
			if (swing.get()) {
				mc.player.swing(InteractionHand.MAIN_HAND);
			}
			return true;
		}
		return false;
	}
}
