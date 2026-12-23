package com.personal.client.module.visuals;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws ores, gravel, tuff and bedrock as plain stone (Y >= 0) or deepslate (Y < 0).
 * Purely visual: the blocks, mining and collisions are unchanged. The swap happens in
 * BlockModelShaperMixin; SectionCompilerMixin supplies the height.
 */
public class OreCamouflage extends Module {
	private final BoolSetting ores = add(new BoolSetting("Ores", true));
	private final BoolSetting gravel = add(new BoolSetting("Gravel", true));
	private final BoolSetting tuff = add(new BoolSetting("Tuff", true));
	private final BoolSetting bedrock = add(new BoolSetting("Bedrock", true));

	/** Section height for the chunk currently being built on this thread, if known. */
	public static final ThreadLocal<Integer> SECTION_MIN_Y = new ThreadLocal<>();

	private static volatile OreCamouflage instance;
	private static volatile boolean on;
	private int lastSignature = -1;

	/** 0 = leave alone, 1 = ore (own variant), 2 = gravel, 3 = tuff, 4 = bedrock. */
	private static final Map<Block, Integer> KIND = new ConcurrentHashMap<>();

	public OreCamouflage() {
		super("Ore Camouflage", "Draws ores, gravel, tuff and bedrock as plain stone or deepslate.", Category.VISUALS);
		instance = this;
	}

	public static boolean active() {
		return on;
	}

	private static int kind(Block b) {
		return KIND.computeIfAbsent(b, block -> {
			String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
			if (path.endsWith("_ore")) {
				// stone and deepslate ores only: nether and end ores are left alone
				if (path.startsWith("nether_") || path.equals("nether_quartz_ore") || path.equals("nether_gold_ore")) {
					return 0;
				}
				return 1;
			}
			if (block == Blocks.GRAVEL) {
				return 2;
			}
			if (block == Blocks.TUFF) {
				return 3;
			}
			return block == Blocks.BEDROCK ? 4 : 0;
		});
	}

	/** The block to draw instead, or null to draw the real one. Called from chunk-building threads. */
	public static BlockState replacement(BlockState state) {
		OreCamouflage m = instance;
		if (m == null) {
			return null;
		}
		Block block = state.getBlock();
		int kind = kind(block);
		if (kind == 0) {
			return null;
		}
		boolean deep;
		if (kind == 1) {
			if (!m.ores.get()) {
				return null;
			}
			// ores keep their own level: deepslate_* ores become deepslate, the rest stone
			deep = BuiltInRegistries.BLOCK.getKey(block).getPath().startsWith("deepslate_");
		} else {
			boolean enabled = switch (kind) {
				case 2 -> m.gravel.get();
				case 3 -> m.tuff.get();
				default -> m.bedrock.get();
			};
			if (!enabled) {
				return null;
			}
			Integer y = SECTION_MIN_Y.get();
			if (y != null) {
				deep = y < 0;
			} else {
				// height unknown (e.g. block particles): tuff and bedrock live deep down, gravel does not
				deep = kind != 2;
			}
		}
		return (deep ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState();
	}

	@Override
	public void onEnable() {
		on = true;
		lastSignature = signature();
		reload();
	}

	@Override
	public void onDisable() {
		on = false;
		reload();
	}

	private int signature() {
		return (ores.get() ? 1 : 0) | (gravel.get() ? 2 : 0) | (tuff.get() ? 4 : 0) | (bedrock.get() ? 8 : 0);
	}

	@Override
	public void onTick() {
		int sig = signature();
		if (sig != lastSignature) {
			lastSignature = sig;
			reload();
		}
	}

	private void reload() {
		if (mc.levelRenderer != null && mc.level != null) {
			mc.levelRenderer.allChanged();
		}
	}
}
