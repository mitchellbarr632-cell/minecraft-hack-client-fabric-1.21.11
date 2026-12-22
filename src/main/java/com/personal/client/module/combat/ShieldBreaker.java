package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.util.CombatUtil;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/** When the player you are looking at is blocking with a shield, swaps to an axe, hits, and swaps back. */
public class ShieldBreaker extends Module {
	private int returnSlot = -1;
	private int returnIn;

	public ShieldBreaker() {
		super("Shield Breaker", "Hits a blocking player with an axe to disable their shield.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.screen != null) {
			return;
		}
		if (returnSlot >= 0 && --returnIn <= 0) {
			CombatUtil.select(returnSlot);
			returnSlot = -1;
		}
		if (returnSlot >= 0) {
			return;
		}
		if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Player target) || !target.isBlocking()) {
			return;
		}
		int axe = CombatUtil.findHotbar(s -> s.is(ItemTags.AXES));
		if (axe < 0) {
			return;
		}
		int old = mc.player.getInventory().getSelectedSlot();
		CombatUtil.select(axe);
		if (CombatUtil.cooledDown(0.9)) {
			CombatUtil.attack(target);
			returnSlot = old;
			returnIn = 3;
		} else {
			CombatUtil.select(old);
		}
	}
}
