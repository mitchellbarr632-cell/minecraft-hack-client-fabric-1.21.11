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

	private record Hit(AABB box, int color) {
	}

	private final java.util.List<Hit> hits = new java.util.ArrayList<>();
	private int scanTicks;

	/** Subclasses call this (from collectExtra) to add their own boxes to the cached result. */
	protected final void addHit(AABB box, int rgb) {
		hits.add(new Hit(box, rgb));
	}

	/** Hook: runs inside each rescan so subclasses can add non-block-entity targets. */
	protected void collectExtra() {
	}

	@Override
	public void onDisable() {
		hits.clear();
		scanTicks = 0;
	}

	/** Rescans twice a second; every frame only draws the saved result. */
	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || scanTicks++ % 10 != 0) {
			return;
		}
		hits.clear();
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
					BlockPos bp = be.getBlockPos();
					if (bp.distSqr(p) > r2 || !matches(be)) {
						continue;
					}
					hits.add(new Hit(new AABB(bp).deflate(0.04), colorFor(be)));
				}
			}
		}
		collectExtra();
	}

	@Override
	public void onRender3D(float partialTick) {
		int f = fill.intValue();
		boolean o = outline.get();
		for (Hit h : hits) {
			if (f > 0) {
				RenderUtil.filledBox(h.box(), h.color(), f);
			}
			if (o) {
				RenderUtil.outlineBox(h.box(), h.color(), 255);
			}
		}
	}
}
