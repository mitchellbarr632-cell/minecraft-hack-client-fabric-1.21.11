package com.personal.client.util;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/** Ore groups shared by X-Ray and Ore ESP. */
public enum OreTypes {
	COAL("Coal", 0x404040, s -> s.is(BlockTags.COAL_ORES)),
	IRON("Iron", 0xD8AF93, s -> s.is(BlockTags.IRON_ORES)),
	COPPER("Copper", 0xE07B53, s -> s.is(BlockTags.COPPER_ORES)),
	GOLD("Gold", 0xFFD700, s -> s.is(BlockTags.GOLD_ORES) || s.is(Blocks.NETHER_GOLD_ORE)),
	REDSTONE("Redstone", 0xFF2020, s -> s.is(BlockTags.REDSTONE_ORES)),
	LAPIS("Lapis", 0x2850FF, s -> s.is(BlockTags.LAPIS_ORES)),
	DIAMOND("Diamond", 0x40FFFF, s -> s.is(BlockTags.DIAMOND_ORES)),
	EMERALD("Emerald", 0x20E050, s -> s.is(BlockTags.EMERALD_ORES)),
	QUARTZ("Nether Quartz", 0xF0F0F0, s -> s.is(Blocks.NETHER_QUARTZ_ORE)),
	DEBRIS("Ancient Debris", 0x8A5A44, s -> s.is(Blocks.ANCIENT_DEBRIS));

	public final String label;
	public final int color;
	private final Predicate<BlockState> test;

	OreTypes(String label, int color, Predicate<BlockState> test) {
		this.label = label;
		this.color = color;
		this.test = test;
	}

	public boolean matches(BlockState state) {
		return test.test(state);
	}

	public static OreTypes of(BlockState state) {
		for (OreTypes t : values()) {
			if (t.matches(state)) {
				return t;
			}
		}
		return null;
	}
}
