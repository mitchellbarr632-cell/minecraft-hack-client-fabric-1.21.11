package com.personal.client.mixin;

import com.mojang.blaze3d.vertex.VertexSorting;
import com.personal.client.module.visuals.OreCamouflage;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tells Ore Camouflage which 16-block-high section is being built on this thread, so gravel, tuff
 * and bedrock can pick stone or deepslate by height (sections split exactly at Y = 0).
 */
@Mixin(SectionCompiler.class)
public class SectionCompilerMixin {
	@Inject(method = "compile", at = @At("HEAD"))
	private void personalclient$begin(SectionPos pos, RenderSectionRegion region, VertexSorting sorting,
		SectionBufferBuilderPack pack, CallbackInfoReturnable<SectionCompiler.Results> cir) {
		OreCamouflage.SECTION_MIN_Y.set(pos.minBlockY());
	}

	@Inject(method = "compile", at = @At("RETURN"))
	private void personalclient$end(SectionPos pos, RenderSectionRegion region, VertexSorting sorting,
		SectionBufferBuilderPack pack, CallbackInfoReturnable<SectionCompiler.Results> cir) {
		OreCamouflage.SECTION_MIN_Y.remove();
	}
}
