package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ModeSetting;
import com.personal.client.util.OreTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumMap;
import java.util.Map;

/**
 * Hides every block face except the chosen ones. The actual culling happens in BlockRenderMixin,
 * which asks {@link #isVisible(BlockState)}. Chunks are rebuilt when the module is toggled.
 */
public class XRay extends Module {
	private final ModeSetting variant = addPinned(new ModeSetting("Variant", "Both", OreTypes.VARIANTS));
	private final Map<OreTypes, BoolSetting> ores = new EnumMap<>(OreTypes.class);
	private final BoolSetting storage = add(new BoolSetting("Show Spawners / Chests", true));
	private final BoolSetting liquids = add(new BoolSetting("Show Lava", true));
	private final BoolSetting ancient = add(new BoolSetting("Show Obsidian", false));

	public XRay() {
		super("X-Ray", "Only draws selected blocks. Toggle ores below.", Category.VISUAL);
		for (OreTypes t : OreTypes.values()) {
			boolean def = t != OreTypes.COAL && t != OreTypes.COPPER;
			ores.put(t, add(new BoolSetting(t.label, def)));
		}
	}

	/** Read by the mixin on chunk-mesher threads for every face, so keep these as plain volatile fields. */
	private static volatile XRay instance;
	private static volatile boolean on;

	public static boolean active() {
		return on;
	}

	public static XRay get() {
		return instance;
	}

	public boolean isVisible(BlockState state) {
		OreTypes t = OreTypes.of(state);
		if (t != null) {
			return ores.get(t).get() && OreTypes.variantAllowed(variant.get(), state);
		}
		if (storage.get() && (state.is(Blocks.SPAWNER) || state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)
			|| state.is(Blocks.ENDER_CHEST) || state.is(Blocks.BARREL))) {
			return true;
		}
		if (liquids.get() && state.is(Blocks.LAVA)) {
			return true;
		}
		return ancient.get() && state.is(Blocks.OBSIDIAN);
	}

	@Override
	public void onEnable() {
		instance = this;
		on = true;
		reloadWorld();
	}

	@Override
	public void onDisable() {
		on = false;
		reloadWorld();
	}

	private void reloadWorld() {
		if (mc.levelRenderer != null && mc.level != null) {
			mc.levelRenderer.allChanged();
		}
	}
}
