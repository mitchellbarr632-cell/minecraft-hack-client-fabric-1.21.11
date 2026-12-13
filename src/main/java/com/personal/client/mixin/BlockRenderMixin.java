package com.personal.client.mixin;

import com.personal.client.module.render.XRay;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * X-Ray: while enabled, a face is drawn only if its own block is on the visible list.
 * Note: this hooks vanilla's chunk mesher. Rendering mods that replace it (e.g. Sodium) bypass it.
 */
@Mixin(Block.class)
public class BlockRenderMixin {
	@Inject(method = "shouldRenderFace", at = @At("HEAD"), cancellable = true)
	private static void personalclient$xray(BlockState state, BlockState neighbor, Direction direction, CallbackInfoReturnable<Boolean> cir) {
		if (XRay.active()) {
			XRay xray = XRay.get();
			if (xray != null) {
				cir.setReturnValue(xray.isVisible(state));
			}
		}
	}
}
