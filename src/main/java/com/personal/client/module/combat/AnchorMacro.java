package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.CombatUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Look at a respawn anchor: it gets charged with glowstone and then set off with the item in your
 * "Detonate Slot" (use a totem or anything that is not glowstone). Anchors only explode outside the Nether.
 */
public class AnchorMacro extends Module {
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 2, 0, 10, 1));
	private final NumberSetting detonateSlot = add(new NumberSetting("Detonate Slot (1-9)", 9, 1, 9, 1));
	private final BoolSetting detonate = add(new BoolSetting("Detonate", true));
	private int cooldown;

	public AnchorMacro() {
		super("Anchor Macro", "Charges and detonates the respawn anchor you look at.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		if (cooldown > 0) {
			cooldown--;
			return;
		}
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos pos = hit.getBlockPos();
		BlockState state = mc.level.getBlockState(pos);
		if (!state.is(Blocks.RESPAWN_ANCHOR)) {
			return;
		}
		int charge = state.getValue(RespawnAnchorBlock.CHARGE);
		if (charge < 1) {
			int glow = CombatUtil.findHotbar(s -> s.is(Items.GLOWSTONE));
			if (glow < 0) {
				return;
			}
			CombatUtil.select(glow);
			CombatUtil.useOn(pos, hit.getDirection());
			cooldown = delay.intValue();
		} else if (detonate.get()) {
			CombatUtil.select(detonateSlot.intValue() - 1);
			CombatUtil.useOn(pos, hit.getDirection());
			cooldown = delay.intValue();
		}
	}
}
