package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Marks floor tiles where hostile mobs can spawn. Red: block light 0 and no sky light (always spawnable).
 * Yellow: block light 0 but sky light present (spawnable at night). Rescans every half second.
 */
public class LightOverlay extends Module {
	private final BoolSetting limitY = addPinned(new BoolSetting("Ignore Above Y", false));
	private final NumberSetting maxY = addPinned(new NumberSetting("Max Y Level", 16, -64, 320, 1));
	private final NumberSetting range = add(new NumberSetting("Range", 10, 3, 24, 1));

	private record Tile(BlockPos pos, boolean always) {
	}

	private final List<Tile> tiles = new ArrayList<>();
	private int ticks;

	public LightOverlay() {
		super("Light Overlay", "Shows where mobs can spawn.", Category.RENDER);
	}

	@Override
	public void onDisable() {
		tiles.clear();
	}

	@Override
	public void onTick() {
		if (ticks++ % 20 != 0 || mc.level == null || mc.player == null) {
			return;
		}
		tiles.clear();
		BlockPos c = mc.player.blockPosition();
		int r = range.intValue();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = -r; x <= r; x++) {
			for (int y = -r / 2; y <= r / 2; y++) {
				for (int z = -r; z <= r; z++) {
					pos.set(c.getX() + x, c.getY() + y, c.getZ() + z);
					if (limitY.get() && pos.getY() > maxY.intValue()) {
						continue;
					}
					BlockState here = mc.level.getBlockState(pos);
					if (!here.isAir() && (!here.getCollisionShape(mc.level, pos).isEmpty() || !here.getFluidState().isEmpty())) {
						continue;
					}
					BlockPos below = pos.below();
					BlockState floor = mc.level.getBlockState(below);
					if (!floor.isFaceSturdy(mc.level, below, Direction.UP)) {
						continue;
					}
					if (mc.level.getBrightness(LightLayer.BLOCK, pos) > 0) {
						continue;
					}
					boolean dark = mc.level.getBrightness(LightLayer.SKY, pos) == 0;
					tiles.add(new Tile(pos.immutable(), dark));
				}
			}
		}
	}

	@Override
	public void onRender3D(float partialTick) {
		for (Tile t : tiles) {
			BlockPos p = t.pos();
			int color = t.always() ? 0xFF3030 : 0xFFD030;
			RenderUtil.flatQuad(p.getX() + 0.15, p.getY() + 0.02, p.getZ() + 0.15, p.getX() + 0.85, p.getZ() + 0.85, color, 150);
		}
	}
}
