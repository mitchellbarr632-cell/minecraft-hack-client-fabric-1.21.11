package com.personal.client.module.render;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

public class HopperEsp extends BlockEntityEsp {
	public HopperEsp() {
		super("Hopper ESP", "Highlights hoppers through walls.", 0x6FA8FF);
	}

	@Override
	protected boolean matches(BlockEntity be) {
		return be instanceof HopperBlockEntity;
	}
}
