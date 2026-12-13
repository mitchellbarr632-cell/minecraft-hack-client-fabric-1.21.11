package com.personal.client.util;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Finds blocks matching a predicate around a point, skipping whole chunk sections via their palette. */
public final class BlockScanner {
	private BlockScanner() {
	}

	public static List<BlockPos> scan(ClientLevel level, BlockPos center, int radius, int maxResults, Predicate<BlockState> predicate) {
		List<BlockPos> out = new ArrayList<>();
		int minY = level.getMinY();
		int r2 = radius * radius;

		int cxMin = (center.getX() - radius) >> 4;
		int cxMax = (center.getX() + radius) >> 4;
		int czMin = (center.getZ() - radius) >> 4;
		int czMax = (center.getZ() + radius) >> 4;

		for (int cx = cxMin; cx <= cxMax; cx++) {
			for (int cz = czMin; cz <= czMax; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					LevelChunkSection section = sections[i];
					if (section == null || section.hasOnlyAir()) {
						continue;
					}
					int baseY = minY + i * 16;
					if (baseY + 15 < center.getY() - radius || baseY > center.getY() + radius) {
						continue;
					}
					if (!section.maybeHas(predicate)) {
						continue;
					}
					for (int x = 0; x < 16; x++) {
						for (int y = 0; y < 16; y++) {
							for (int z = 0; z < 16; z++) {
								BlockState state = section.getBlockState(x, y, z);
								if (!predicate.test(state)) {
									continue;
								}
								int wx = (cx << 4) + x;
								int wy = baseY + y;
								int wz = (cz << 4) + z;
								int dx = wx - center.getX();
								int dy = wy - center.getY();
								int dz = wz - center.getZ();
								if (dx * dx + dy * dy + dz * dz > r2) {
									continue;
								}
								out.add(new BlockPos(wx, wy, wz));
								if (out.size() >= maxResults) {
									return out;
								}
							}
						}
					}
				}
			}
		}
		return out;
	}
}
