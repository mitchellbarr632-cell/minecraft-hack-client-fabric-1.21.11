package com.personal.client.module.render;

import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Signs (block entities) and item frames (entities), outlined through walls. */
public class SignFrameEsp extends BlockEntityEsp {
	private final BoolSetting signs = add(new BoolSetting("Signs", true));
	private final BoolSetting frames = add(new BoolSetting("Item Frames", true));
	private final BoolSetting onlyFilled = add(new BoolSetting("Only Frames With Items", false));

	public SignFrameEsp() {
		super("Sign & Frame ESP", "Outlines signs and item frames.", 0xFFF06B);
	}

	@Override
	protected boolean matches(BlockEntity be) {
		return signs.get() && be.getBlockState().is(BlockTags.ALL_SIGNS);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (signs.get()) {
			super.onRender3D(partialTick);
		}
		if (!frames.get() || mc.level == null || mc.player == null) {
			return;
		}
		double r = range.get();
		double r2 = r * r;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof ItemFrame frame) || e.distanceToSqr(mc.player) > r2) {
				continue;
			}
			if (onlyFilled.get() && frame.getItem().isEmpty()) {
				continue;
			}
			var box = e.getBoundingBox();
			if (fill.intValue() > 0) {
				RenderUtil.filledBox(box, color.get(), fill.intValue());
			}
			if (outline.get()) {
				RenderUtil.outlineBox(box, color.get(), 255);
			}
		}
	}
}
