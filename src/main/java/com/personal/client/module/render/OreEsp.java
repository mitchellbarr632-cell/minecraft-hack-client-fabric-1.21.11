package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ModeSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.BlockScanner;
import com.personal.client.util.OreTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Outlines ores through walls without hiding the rest of the world. Rescans twice a second. */
public class OreEsp extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 32, 8, 64, 1));
	private final NumberSetting maxBlocks = add(new NumberSetting("Max Blocks", 800, 100, 3000, 100));
	private final BoolSetting filled = add(new BoolSetting("Filled", false));
	private final ModeSetting variant = addPinned(new ModeSetting("Variant", "Both", OreTypes.VARIANTS));
	private final Map<OreTypes, BoolSetting> ores = new EnumMap<>(OreTypes.class);

	private final List<BlockPos> found = new ArrayList<>();
	private int ticks;

	public OreEsp() {
		super("Ore ESP", "Outlines ores through walls.", Category.ESP);
		for (OreTypes t : OreTypes.values()) {
			boolean def = t != OreTypes.COAL && t != OreTypes.COPPER;
			ores.put(t, add(new BoolSetting(t.label, def)));
		}
	}

	@Override
	public void onDisable() {
		found.clear();
	}

	@Override
	public void onTick() {
		if (ticks++ % 10 != 0 || mc.level == null || mc.player == null) {
			return;
		}
		List<BlockPos> result = BlockScanner.scan(mc.level, mc.player.blockPosition(), range.intValue(),
			maxBlocks.intValue(), state -> {
				OreTypes t = OreTypes.of(state);
				return t != null && ores.get(t).get() && OreTypes.variantAllowed(variant.get(), state);
			});
		found.clear();
		found.addAll(result);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.level == null) {
			return;
		}
		for (BlockPos pos : found) {
			OreTypes t = OreTypes.of(mc.level.getBlockState(pos));
			if (t == null) {
				continue;
			}
			AABB box = new AABB(pos).deflate(0.02);
			if (filled.get()) {
				RenderUtil.filledBox(box, t.color, 70);
			}
			RenderUtil.outlineBox(box, t.color, 255);
		}
	}
}
