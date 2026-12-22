package com.personal.client.mixin;

import com.personal.client.module.combat.Hitbox;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets Hitbox make other players easier to hit by growing the radius used when aiming. */
@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "getPickRadius", at = @At("RETURN"), cancellable = true)
	private void personalclient$hitbox(CallbackInfoReturnable<Float> cir) {
		float extra = Hitbox.extraFor((Entity) (Object) this);
		if (extra > 0f) {
			cir.setReturnValue(cir.getReturnValueF() + extra);
		}
	}
}
