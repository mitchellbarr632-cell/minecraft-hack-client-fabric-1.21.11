package com.personal.client.mixin;

import com.personal.client.module.ModuleManager;
import com.personal.client.module.render.Freecam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While Freecam is on, the mouse wheel changes its speed instead of switching hotbar slots. */
@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void personalclient$freecamScroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
		if (Freecam.isActive() && Minecraft.getInstance().screen == null) {
			ModuleManager.INSTANCE.get(Freecam.class).adjustSpeed(yOffset);
			ci.cancel();
		}
	}
}
