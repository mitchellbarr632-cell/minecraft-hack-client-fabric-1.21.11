package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

/** Shared logic for ESP modules that highlight block entities (chests, barrels, hoppers...). */
public abstract class BlockEntityEsp extends Module {
	protected final NumberSetting range = add(new NumberSetting("Range", 64, 8, 160, 1));
	protected final NumberSetting fill = add(new NumberSetting("Fill Opacity", 50, 0, 255, 5));
	protected final BoolSetting outline = add(new BoolSetting("Outline", true));
	protected final ColorSetting color;

	protected BlockEntityEsp(String name, String description, int defaultColor) {
		super(name, description, Category.RENDER);
		this.color = add(new ColorSetting("Color", defaultColor));
	}

	protected abstract boolean matches(BlockEntity be);

	/** Lets a subclass pick a per-type colour; default is the module colour. */
	protected int colorFor(BlockEntity be) {
		return color.get();
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		BlockPos p = mc.player.blockPosition();
		int r = range.intValue();
		double r2 = (double) r * r;
		int cxMin = (p.getX() - r) >> 4, cxMax = (p.getX() + r) >> 4;
		int czMin = (p.getZ() - r) >> 4, czMax = (p.getZ() + r) >> 4;

		for (int cx = cxMin; cx <= cxMax; cx++) {
			for (int cz = czMin; cz <= czMax; cz++) {
				LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (!matches(be)) {
						continue;
					}
					BlockPos bp = be.getBlockPos();
					if (bp.distSqr(p) > r2) {
						continue;
					}
					AABB box = new AABB(bp).deflate(0.04);
					int col = colorFor(be);
					if (fill.intValue() > 0) {
						RenderUtil.filledBox(box, col, fill.intValue());
					}
					if (outline.get()) {
						RenderUtil.outlineBox(box, col, 255);
					}
				}
			}
		}
	}
}
