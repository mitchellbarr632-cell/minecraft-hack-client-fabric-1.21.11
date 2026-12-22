package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.core.BlockPos;

/** Draws the edges of nearby chunks as vertical lines, with optional 16-block sub-chunk planes. */
public class ChunkBorders extends Module {
	private final NumberSetting radius = add(new NumberSetting("Chunk Radius", 2, 1, 6, 1));
	private final NumberSetting height = add(new NumberSetting("Line Height", 24, 8, 96, 4));
	private final BoolSetting floor = add(new BoolSetting("Section Floor Lines", true));
	private final ColorSetting color = add(new ColorSetting("Color", 0xFFD040));

	public ChunkBorders() {
		super("Chunk Borders", "Shows chunk edges around you.", Category.RENDER);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.player == null) {
			return;
		}
		BlockPos p = mc.player.blockPosition();
		int pcx = p.getX() >> 4;
		int pcz = p.getZ() >> 4;
		int r = radius.intValue();
		double y0 = p.getY() - height.get() / 2;
		double y1 = p.getY() + height.get() / 2;

		for (int cx = pcx - r; cx <= pcx + r + 1; cx++) {
			for (int cz = pcz - r; cz <= pcz + r + 1; cz++) {
				boolean own = (cx == pcx || cx == pcx + 1) && (cz == pcz || cz == pcz + 1);
				double t = own ? 0.03 : 0.015;
				int a = own ? 255 : 120;
				RenderUtil.verticalLine(cx * 16.0, y0, y1, cz * 16.0, t, color.get(), a);
			}
		}
		if (floor.get()) {
			int baseY = (p.getY() >> 4) << 4;
			double x0 = pcx * 16.0, z0 = pcz * 16.0;
			for (int level = -16; level <= 32; level += 16) {
				double y = baseY + level;
				RenderUtil.flatQuad(x0, y, z0, x0 + 16, z0 + 0.06, color.get(), 140);
				RenderUtil.flatQuad(x0, y, z0 + 16 - 0.06, x0 + 16, z0 + 16, color.get(), 140);
				RenderUtil.flatQuad(x0, y, z0, x0 + 0.06, z0 + 16, color.get(), 140);
				RenderUtil.flatQuad(x0 + 16 - 0.06, y, z0, x0 + 16, z0 + 16, color.get(), 140);
			}
		}
	}
}
