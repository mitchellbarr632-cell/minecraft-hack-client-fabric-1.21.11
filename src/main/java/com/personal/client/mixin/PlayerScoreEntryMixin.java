package com.personal.client.mixin;

import com.personal.client.module.donut.NameChanger;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.scores.PlayerScoreEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sidebar scoreboard lines that carry their own display text. */
@Mixin(PlayerScoreEntry.class)
public class PlayerScoreEntryMixin {
	@Inject(method = "ownerName", at = @At("RETURN"), cancellable = true)
	private void personalclient$rename(CallbackInfoReturnable<Component> cir) {
		MutableComponent changed = NameChanger.rewrite(cir.getReturnValue());
		if (changed != null) {
			cir.setReturnValue(changed);
		}
	}
}
