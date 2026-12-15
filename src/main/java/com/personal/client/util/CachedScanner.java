package com.personal.client.util;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Finds blocks per chunk and remembers the answer. Only a couple of out-of-date chunks are rescanned
 * per call (nearest first), so the work is spread over many ticks instead of causing a lag spike.
 */
public final class CachedScanner {
	private static final class Entry {
		final int cx;
		final int cz;
		final List<BlockPos> list;
		final long tick;

		Entry(int cx, int cz, List<BlockPos> list, long tick) {
			this.cx = cx;
			this.cz = cz;
			this.list = list;
			this.tick = tick;
		}
	}

	private final Map<Long, Entry> cache = new HashMap<>();
	private final int ttl;
	private int signature = Integer.MIN_VALUE;
	private ClientLevel lastLevel;

	public CachedScanner(int ttlTicks) {
		this.ttl = ttlTicks;
	}

	public void clear() {
		cache.clear();
	}

	/**
	 * @param signature any number that changes when the predicate's meaning changes (settings), so old answers are dropped
	 * @param chunkBudget how many out-of-date chunks may be rescanned in this call
	 */
	public List<BlockPos> query(ClientLevel level, BlockPos center, int radius, int maxResults, int signature,
								long tick, int chunkBudget, Predicate<BlockState> predicate) {
		if (level != lastLevel || signature != this.signature) {
			cache.clear();
			lastLevel = level;
			this.signature = signature;
		}
		int cxMin = (center.getX() - radius) >> 4;
		int cxMax = (center.getX() + radius) >> 4;
		int czMin = (center.getZ() - radius) >> 4;
		int czMax = (center.getZ() + radius) >> 4;
		int pcx = center.getX() >> 4;
		int pcz = center.getZ() >> 4;

		cache.values().removeIf(e -> e.cx < cxMin - 2 || e.cx > cxMax + 2 || e.cz < czMin - 2 || e.cz > czMax + 2);

		List<int[]> stale = new ArrayList<>();
		for (int cx = cxMin; cx <= cxMax; cx++) {
			for (int cz = czMin; cz <= czMax; cz++) {
				Entry e = cache.get(key(cx, cz));
				if (e == null || tick - e.tick > ttl) {
					stale.add(new int[]{cx, cz});
				}
			}
		}
		stale.sort((a, b) -> Integer.compare(dist2(a, pcx, pcz), dist2(b, pcx, pcz)));
		for (int i = 0; i < stale.size() && i < chunkBudget; i++) {
			int[] c = stale.get(i);
			LevelChunk chunk = level.getChunkSource().getChunkNow(c[0], c[1]);
			if (chunk == null) {
				continue;
			}
			cache.put(key(c[0], c[1]), new Entry(c[0], c[1], scanChunk(level, chunk, c[0], c[1], predicate), tick));
		}

		List<BlockPos> out = new ArrayList<>();
		long r2 = (long) radius * radius;
		for (Entry e : cache.values()) {
			if (e.cx < cxMin || e.cx > cxMax || e.cz < czMin || e.cz > czMax) {
				continue;
			}
			for (BlockPos p : e.list) {
				long dx = p.getX() - center.getX();
				long dy = p.getY() - center.getY();
				long dz = p.getZ() - center.getZ();
				if (dx * dx + dy * dy + dz * dz <= r2) {
					out.add(p);
					if (out.size() >= maxResults) {
						return out;
					}
				}
			}
		}
		return out;
	}

	private static int dist2(int[] c, int pcx, int pcz) {
		int dx = c[0] - pcx;
		int dz = c[1] - pcz;
		return dx * dx + dz * dz;
	}

	private static long key(int cx, int cz) {
		return ((long) cx << 32) ^ (cz & 0xFFFFFFFFL);
	}

	private static List<BlockPos> scanChunk(ClientLevel level, LevelChunk chunk, int cx, int cz, Predicate<BlockState> predicate) {
		List<BlockPos> out = new ArrayList<>();
		int minY = level.getMinY();
		LevelChunkSection[] sections = chunk.getSections();
		for (int i = 0; i < sections.length; i++) {
			LevelChunkSection section = sections[i];
			if (section == null || section.hasOnlyAir() || !section.maybeHas(predicate)) {
				continue;
			}
			int baseY = minY + i * 16;
			for (int x = 0; x < 16; x++) {
				for (int y = 0; y < 16; y++) {
					for (int z = 0; z < 16; z++) {
						if (predicate.test(section.getBlockState(x, y, z))) {
							out.add(new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z));
							if (out.size() >= 400) {
								return out;
							}
						}
					}
				}
			}
		}
		return out;
	}
}
