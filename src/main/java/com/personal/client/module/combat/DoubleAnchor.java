package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.CombatUtil;
import com.personal.client.util.InvUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * One-shot (bind a key): looks at a block, stacks two respawn anchors on it, charges both with glowstone
 * and sets them both off. Needs 2 anchors, glowstone, and something to detonate with in the chosen slot.
 */
public class DoubleAnchor extends Module {
	private final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 2, 1, 10, 1));
	private final NumberSetting detonateSlot = add(new NumberSetting("Detonate Slot (1-9)", 9, 1, 9, 1));
	private final Deque<Runnable> steps = new ArrayDeque<>();
	private int wait;

	public DoubleAnchor() {
		super("Double Anchor", "Places, charges and detonates two stacked anchors. Bind a key.", Category.COMBAT);
	}

	@Override
	public void onEnable() {
		steps.clear();
		wait = 0;
		if (mc.player == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			InvUtil.message("Double Anchor: look at a block first.");
			setEnabled(false);
			return;
		}
		int anchor = CombatUtil.findHotbar(s -> s.is(Items.RESPAWN_ANCHOR));
		int glow = CombatUtil.findHotbar(s -> s.is(Items.GLOWSTONE));
		if (anchor < 0 || glow < 0) {
			InvUtil.message("Double Anchor: needs respawn anchors and glowstone in the hotbar.");
			setEnabled(false);
			return;
		}
		int boom = detonateSlot.intValue() - 1;
		BlockPos clicked = hit.getBlockPos();
		Direction face = hit.getDirection();
		BlockPos a = clicked.relative(face);
		BlockPos b = a.above();

		steps.add(() -> { CombatUtil.select(anchor); CombatUtil.useOn(clicked, face); });
		steps.add(() -> { CombatUtil.select(anchor); CombatUtil.useOn(a, Direction.UP); });
		steps.add(() -> { CombatUtil.select(glow); CombatUtil.useOn(a, Direction.UP); });
		steps.add(() -> { CombatUtil.select(glow); CombatUtil.useOn(b, Direction.UP); });
		steps.add(() -> { CombatUtil.select(boom); CombatUtil.useOn(b, Direction.UP); });
		steps.add(() -> { CombatUtil.select(boom); CombatUtil.useOn(a, Direction.UP); });
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (wait > 0) {
			wait--;
			return;
		}
		Runnable next = steps.poll();
		if (next == null) {
			setEnabled(false);
			return;
		}
		next.run();
		wait = delay.intValue();
	}
}
