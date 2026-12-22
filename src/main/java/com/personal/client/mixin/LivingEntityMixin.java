package com.personal.client.mixin;

import com.personal.client.module.client.SwingSpeed;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swing Speed: changes how many ticks your own arm swing lasts. */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
	private void personalclient$swing(CallbackInfoReturnable<Integer> cir) {
		if (SwingSpeed.isOn() && (Object) this == Minecraft.getInstance().player) {
			cir.setReturnValue(SwingSpeed.duration());
		}
	}
}
