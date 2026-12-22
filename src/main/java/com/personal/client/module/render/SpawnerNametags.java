package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.ScreenProjector;
import com.personal.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** A floating "Spawner  23m" label over every spawner in range. */
public class SpawnerNametags extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 96, 16, 192, 8));
	private final List<BlockPos> spawners = new ArrayList<>();
	private int ticks;

	public SpawnerNametags() {
		super("Spawner Nametags", "Labels spawners with their distance.", Category.RENDER);
	}

	@Override
	public void onDisable() {
		spawners.clear();
	}

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || ticks++ % 20 != 0) {
			return;
		}
		spawners.clear();
		BlockPos p = mc.player.blockPosition();
		int r = range.intValue();
		for (int cx = (p.getX() - r) >> 4; cx <= (p.getX() + r) >> 4; cx++) {
			for (int cz = (p.getZ() - r) >> 4; cz <= (p.getZ() + r) >> 4; cz++) {
				LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity be : chunk.getBlockEntities().values()) {
					if (be.getBlockState().is(Blocks.SPAWNER) && be.getBlockPos().distSqr(p) <= (double) r * r) {
						spawners.add(be.getBlockPos());
					}
				}
			}
		}
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		for (BlockPos bp : spawners) {
			double[] s = ScreenProjector.project(new Vec3(bp.getX() + 0.5, bp.getY() + 1.4, bp.getZ() + 0.5), partialTick);
			if (s == null) {
				continue;
			}
			String text = "Spawner  " + Math.round(Math.sqrt(mc.player.distanceToSqr(bp.getX() + 0.5, bp.getY(), bp.getZ() + 0.5))) + "m";
			int w = mc.font.width(text);
			int x = (int) s[0] - w / 2;
			int y = (int) s[1] - 4;
			g.fill(x - 3, y - 2, x + w + 3, y + 10, 0xAA000000);
			g.drawString(mc.font, text, x, y, 0xFFB57CFF, false);
		}
	}
}
