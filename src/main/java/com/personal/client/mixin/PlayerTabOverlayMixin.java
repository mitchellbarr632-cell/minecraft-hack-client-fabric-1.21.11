package com.personal.client.mixin;

import com.personal.client.module.donut.NameChanger;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Servers like DonutSMP set their own tab-list names, which skip the team-name path, so rewrite them here too. */
@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void personalclient$rename(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
		MutableComponent changed = NameChanger.rewrite(cir.getReturnValue());
		if (changed != null) {
			cir.setReturnValue(changed);
		}
	}
}
