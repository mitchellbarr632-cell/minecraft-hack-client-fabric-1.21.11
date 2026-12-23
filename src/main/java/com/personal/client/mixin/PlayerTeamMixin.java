package com.personal.client.mixin;

import com.personal.client.module.donut.NameChanger;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla builds every displayed player name (tab list, name above the head, scoreboard lines)
 * through this one method, so Name Changer rewrites the result here.
 */
@Mixin(PlayerTeam.class)
public class PlayerTeamMixin {
	@Inject(method = "formatNameForTeam", at = @At("RETURN"), cancellable = true)
	private static void personalclient$rename(Team team, Component name, CallbackInfoReturnable<MutableComponent> cir) {
		MutableComponent changed = NameChanger.rewrite(cir.getReturnValue());
		if (changed != null) {
			cir.setReturnValue(changed);
		}
	}
}
