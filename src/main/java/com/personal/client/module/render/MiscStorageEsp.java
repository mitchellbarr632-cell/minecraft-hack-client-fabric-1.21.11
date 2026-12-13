package com.personal.client.module.render;

import com.personal.client.setting.BoolSetting;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

/** Shulker boxes, furnaces (all kinds) and spawners, each with its own toggle. */
public class MiscStorageEsp extends BlockEntityEsp {
	private final BoolSetting shulkers = add(new BoolSetting("Shulker Boxes", true));
	private final BoolSetting furnaces = add(new BoolSetting("Furnaces", true));
	private final BoolSetting spawners = add(new BoolSetting("Spawners", true));

	public MiscStorageEsp() {
		super("Storage ESP+", "Shulker boxes, furnaces and spawners.", 0xFF55FF);
	}

	@Override
	protected boolean matches(BlockEntity be) {
		return (shulkers.get() && be instanceof ShulkerBoxBlockEntity)
			|| (furnaces.get() && be instanceof AbstractFurnaceBlockEntity)
			|| (spawners.get() && be instanceof SpawnerBlockEntity);
	}

	@Override
	protected int colorFor(BlockEntity be) {
		if (be instanceof ShulkerBoxBlockEntity) {
			return 0xFF55FF;
		}
		if (be instanceof AbstractFurnaceBlockEntity) {
			return 0xFF6B3D;
		}
		if (be instanceof SpawnerBlockEntity) {
			return 0x7B2CFF;
		}
		return color.get();
	}
}
