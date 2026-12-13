package com.personal.client.util;

import net.minecraft.world.level.Level;

/** Small helpers for dimension ids, without depending on ResourceKey method names. */
public final class Dim {
	private Dim() {
	}

	/** e.g. "minecraft:overworld" */
	public static String id(Level level) {
		String s = level.dimension().toString(); // ResourceKey[minecraft:dimension / minecraft:overworld]
		int slash = s.lastIndexOf('/');
		String tail = slash >= 0 ? s.substring(slash + 1) : s;
		return tail.replace("]", "").trim();
	}

	public static boolean isOverworld(Level level) {
		return level.dimension() == Level.OVERWORLD;
	}

	public static boolean isNether(Level level) {
		return level.dimension() == Level.NETHER;
	}

	public static boolean isEnd(Level level) {
		return level.dimension() == Level.END;
	}
}
