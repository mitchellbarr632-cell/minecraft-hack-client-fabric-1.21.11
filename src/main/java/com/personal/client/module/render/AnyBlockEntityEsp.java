package com.personal.client.module.render;

import net.minecraft.world.level.block.entity.BlockEntity;

/** Outlines every block entity (chests, signs, beds, banners, spawners, heads, anything with extra data). */
public class AnyBlockEntityEsp extends BlockEntityEsp {
	public AnyBlockEntityEsp() {
		super("Block Entity ESP", "Outlines every block entity in range.", 0x66CCFF);
	}

	@Override
	protected boolean matches(BlockEntity be) {
		return true;
	}
}
