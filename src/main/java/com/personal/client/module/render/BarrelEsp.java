package com.personal.client.module.render;

import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

public class BarrelEsp extends BlockEntityEsp {
	public BarrelEsp() {
		super("Barrel ESP", "Highlights barrels through walls.", 0xC98A4B);
	}

	@Override
	protected boolean matches(BlockEntity be) {
		return be instanceof BarrelBlockEntity;
	}
}
