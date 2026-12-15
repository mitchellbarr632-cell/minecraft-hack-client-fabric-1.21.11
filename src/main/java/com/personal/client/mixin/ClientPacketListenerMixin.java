package com.personal.client.mixin;

import com.personal.client.module.world.SoundDetector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Feeds sound packets to the Sound Detector. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handleSoundEvent", at = @At("HEAD"))
	private void personalclient$sound(ClientboundSoundPacket packet, CallbackInfo ci) {
		// The handler runs once on the network thread and again on the game thread; only use the second.
		if (!Minecraft.getInstance().isSameThread()) {
			return;
		}
		try {
			SoundDetector.onSound(String.valueOf(packet.getSound().value()), packet.getX(), packet.getY(), packet.getZ());
		} catch (Throwable ignored) {
			// never break the game over a detector
		}
	}
}
