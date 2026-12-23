package com.personal.client.mixin;

import com.personal.client.module.donut.NameChanger;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Many servers (DonutSMP included) put the player's name in the scoreboard's title line. */
@Mixin(Objective.class)
public class ObjectiveMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
	private void personalclient$title(CallbackInfoReturnable<Component> cir) {
		MutableComponent changed = NameChanger.rewrite(cir.getReturnValue());
		if (changed != null) {
			cir.setReturnValue(changed);
		}
	}

	@Inject(method = "getFormattedDisplayName", at = @At("RETURN"), cancellable = true)
	private void personalclient$formattedTitle(CallbackInfoReturnable<Component> cir) {
		MutableComponent changed = NameChanger.rewrite(cir.getReturnValue());
		if (changed != null) {
			cir.setReturnValue(changed);
		}
	}
}
