package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.BlockScanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Highlights any block you search for. Use the chat command: /find diamond_ore  (or /find off). */
public class BlockFinder extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 48, 8, 96, 1));
	private final NumberSetting maxBlocks = add(new NumberSetting("Max Blocks", 500, 50, 3000, 50));
	private final BoolSetting filled = add(new BoolSetting("Filled", false));
	private final ColorSetting color = add(new ColorSetting("Color", 0x00E5FF));

	private final Set<Block> targets = new HashSet<>();
	private final com.personal.client.util.CachedScanner scanner = new com.personal.client.util.CachedScanner(100);
	private final List<BlockPos> found = new ArrayList<>();
	private String query = "";
	private int ticks;

	public BlockFinder() {
		super("Block ESP", "Highlights a block you search for with /find <name>.", Category.RENDER);
	}

	/** Returns how many block types matched. Turns the module on when something matched. */
	public int setQuery(String text) {
		String s = text.toLowerCase().trim().replace(' ', '_');
		Set<Block> exact = new HashSet<>();
		Set<Block> partial = new HashSet<>();
		for (Block b : BuiltInRegistries.BLOCK) {
			if (b.defaultBlockState().isAir()) {
				continue;
			}
			String path = BuiltInRegistries.BLOCK.getKey(b).getPath();
			if (path.equals(s)) {
				exact.add(b);
			} else if (path.contains(s)) {
				partial.add(b);
			}
		}
		targets.clear();
		targets.addAll(exact.isEmpty() ? partial : exact);
		found.clear();
		scanner.clear();
		query = s;
		ticks = 0;
		setEnabled(!targets.isEmpty());
		return targets.size();
	}

	@Override
	public String getHudInfo() {
		return query;
	}

	@Override
	public void onDisable() {
		found.clear();
		scanner.clear();
	}

	@Override
	public void onTick() {
		if (targets.isEmpty() || mc.level == null || mc.player == null || ticks++ % 5 != 0) {
			return;
		}
		List<BlockPos> result = scanner.query(mc.level, mc.player.blockPosition(), range.intValue(),
			maxBlocks.intValue(), targets.hashCode(), ticks, 2, state -> targets.contains(state.getBlock()));
		found.clear();
		found.addAll(result);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.level == null) {
			return;
		}
		for (BlockPos pos : found) {
			if (!targets.contains(mc.level.getBlockState(pos).getBlock())) {
				continue;
			}
			AABB box = new AABB(pos).deflate(0.02);
			if (filled.get()) {
				RenderUtil.filledBox(box, color.get(), 70);
			}
			RenderUtil.outlineBox(box, color.get(), 255);
		}
	}
}
