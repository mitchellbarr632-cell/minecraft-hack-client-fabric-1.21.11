package com.personal.client.mixin;

import com.personal.client.module.render.Freecam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While Freecam is on, the game's "what am I looking at" calculation (the crosshair target, which
 * left and right clicks act on) must come from the real player, not from the detached camera.
 * The camera entity is swapped to the player for the duration of that one method, then put back.
 */
@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Unique
	private Entity personalclient$savedCamera;

	@Inject(method = "pick(F)V", at = @At("HEAD"))
	private void personalclient$targetFromBody(float partialTick, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if ((Freecam.isActive() || com.personal.client.module.misc.Freelook.isActive()) && mc.player != null && personalclient$savedCamera == null
			&& mc.getCameraEntity() != null && mc.getCameraEntity() != mc.player) {
			personalclient$savedCamera = mc.getCameraEntity();
			mc.setCameraEntity(mc.player);
		}
	}

	@Inject(method = "pick(F)V", at = @At("RETURN"))
	private void personalclient$restoreCamera(float partialTick, CallbackInfo ci) {
		if (personalclient$savedCamera != null) {
			Minecraft.getInstance().setCameraEntity(personalclient$savedCamera);
			personalclient$savedCamera = null;
		}
	}
}
