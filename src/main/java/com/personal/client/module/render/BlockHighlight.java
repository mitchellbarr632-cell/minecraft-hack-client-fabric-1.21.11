package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockHighlight extends Module {
	private final ColorSetting color = add(new ColorSetting("Color", 0xFF4FA3));
	private final NumberSetting fill = add(new NumberSetting("Fill Opacity", 60, 0, 255, 5));

	public BlockHighlight() {
		super("Custom Block Outline", "Outlines the block you are looking at in your own colour.", Category.VISUALS);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos pos = hit.getBlockPos();
		BlockState state = mc.level.getBlockState(pos);
		VoxelShape shape = state.getShape(mc.level, pos);
		AABB box = (shape.isEmpty() ? new AABB(pos) : shape.bounds().move(pos)).inflate(0.002);
		if (fill.intValue() > 0) {
			RenderUtil.filledBox(box, color.get(), fill.intValue());
		}
		RenderUtil.outlineBox(box, color.get(), 255);
	}
}
