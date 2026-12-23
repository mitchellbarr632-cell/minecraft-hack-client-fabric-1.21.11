package com.personal.client.mixin;

import com.personal.client.module.visuals.OreCamouflage;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ore Camouflage: draw the stone / deepslate model instead of the ore's own model. */
@Mixin(BlockModelShaper.class)
public abstract class BlockModelShaperMixin {
	@Inject(method = "getBlockModel", at = @At("HEAD"), cancellable = true)
	private void personalclient$camo(BlockState state, CallbackInfoReturnable<BlockStateModel> cir) {
		if (OreCamouflage.active()) {
			BlockState replacement = OreCamouflage.replacement(state);
			if (replacement != null) {
				cir.setReturnValue(((BlockModelShaper) (Object) this).getBlockModel(replacement));
			}
		}
	}
}
