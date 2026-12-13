package com.personal.client.module.render;

import com.personal.client.setting.BoolSetting;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;

public class ChestEsp extends BlockEntityEsp {
	private final BoolSetting trapped = add(new BoolSetting("Trapped Chests", true));
	private final BoolSetting ender = add(new BoolSetting("Ender Chests", true));

	public ChestEsp() {
		super("Chest ESP", "Highlights chests through walls.", 0xFFA500);
	}

	@Override
	protected boolean matches(BlockEntity be) {
		if (be instanceof TrappedChestBlockEntity) {
			return trapped.get();
		}
		if (be instanceof EnderChestBlockEntity) {
			return ender.get();
		}
		return be instanceof ChestBlockEntity;
	}

	@Override
	protected int colorFor(BlockEntity be) {
		if (be instanceof TrappedChestBlockEntity) {
			return 0xFF4040;
		}
		if (be instanceof EnderChestBlockEntity) {
			return 0xB040FF;
		}
		return color.get();
	}
}
