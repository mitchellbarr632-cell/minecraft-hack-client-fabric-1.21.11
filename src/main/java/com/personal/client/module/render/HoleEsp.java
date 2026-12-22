package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Marks one-block holes whose four sides are bedrock or obsidian (the spots crystal fighters stand in).
 * Green = all bedrock, orange = mixed, red = mixed with only obsidian.
 */
public class HoleEsp extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 8, 3, 16, 1));
	private final BoolSetting bedrock = add(new BoolSetting("Bedrock Holes", true));
	private final BoolSetting obsidian = add(new BoolSetting("Obsidian Holes", true));

	private record Hole(BlockPos pos, int color) {
	}

	private final List<Hole> holes = new ArrayList<>();
	private int ticks;

	public HoleEsp() {
		super("Hole ESP", "Shows safe one-block holes.", Category.RENDER);
	}

	@Override
	public void onDisable() {
		holes.clear();
	}

	private static boolean solidSafe(BlockState s) {
		return s.is(Blocks.BEDROCK) || s.is(Blocks.OBSIDIAN);
	}

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || ticks++ % 10 != 0) {
			return;
		}
		holes.clear();
		BlockPos c = mc.player.blockPosition();
		int r = range.intValue();
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int x = -r; x <= r; x++) {
			for (int z = -r; z <= r; z++) {
				for (int y = -4; y <= 3; y++) {
					p.set(c.getX() + x, c.getY() + y, c.getZ() + z);
					if (!mc.level.getBlockState(p).isAir() || !mc.level.getBlockState(p.above()).isAir()) {
						continue;
					}
					if (mc.level.getBlockState(p.below()).isAir()) {
						continue;
					}
					int bed = 0;
					int obs = 0;
					boolean ok = true;
					for (Direction d : Direction.Plane.HORIZONTAL) {
						BlockState s = mc.level.getBlockState(p.relative(d));
						if (s.is(Blocks.BEDROCK)) {
							bed++;
						} else if (s.is(Blocks.OBSIDIAN)) {
							obs++;
						} else {
							ok = false;
							break;
						}
					}
					if (!ok) {
						continue;
					}
					if (bed == 4 && bedrock.get()) {
						holes.add(new Hole(p.immutable(), 0x44FF66));
					} else if (bed < 4 && obs == 4 && obsidian.get()) {
						holes.add(new Hole(p.immutable(), 0xFF4444));
					} else if (bed < 4 && bed > 0 && obsidian.get()) {
						holes.add(new Hole(p.immutable(), 0xFFA033));
					}
				}
			}
		}
	}

	@Override
	public void onRender3D(float partialTick) {
		for (Hole h : holes) {
			BlockPos b = h.pos();
			RenderUtil.flatQuad(b.getX() + 0.1, b.getY() + 0.02, b.getZ() + 0.1, b.getX() + 0.9, b.getZ() + 0.9, h.color(), 150);
		}
	}
}
