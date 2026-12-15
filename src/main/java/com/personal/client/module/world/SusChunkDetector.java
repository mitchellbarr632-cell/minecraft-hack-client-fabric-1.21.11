package com.personal.client.module.world;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.module.ModuleManager;
import com.personal.client.module.utility.Waypoints;
import com.personal.client.render.RenderUtil;
import com.personal.client.render.ScreenProjector;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.Dim;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scores every loaded chunk for signs of player activity or long-running growth, both underground
 * and on the surface, and highlights the chunks that pass the threshold.
 *
 * What is scored:
 *  - Amethyst: many fully grown clusters, and clusters with no budding amethyst in the chunk
 *    (budding blocks cannot be moved, so clusters without one were placed or carried in).
 *  - Kelp: tall columns and fully aged (age 25) tops, which need a lot of loaded time to reach.
 *  - Player-made blocks that do not generate naturally (hoppers, observers, pistons, shulker boxes...).
 *  - Storage clusters (many chests/barrels/hoppers/shulkers close together).
 *  - Blocks that are wrong for the dimension or depth (stone in the Nether, normal ore deep below 0...).
 * Only blocks the client has actually been sent can be seen, so unloaded areas are never scanned.
 */
public class SusChunkDetector extends Module {
	// ------------------------------------------------------------------ settings
	private final NumberSetting radius = add(new NumberSetting("Scan Radius (chunks)", 8, 2, 16, 1));
	private final NumberSetting threshold = add(new NumberSetting("Flag Score", 20, 5, 100, 1));
	private final BoolSetting underground = add(new BoolSetting("Scan Underground", true));
	private final BoolSetting surface = add(new BoolSetting("Scan Surface", true));
	private final NumberSetting amethystMin = add(new NumberSetting("Amethyst Clusters", 6, 1, 40, 1));
	private final NumberSetting kelpMin = add(new NumberSetting("Kelp Height", 20, 5, 26, 1));
	private final NumberSetting perTick = add(new NumberSetting("Chunks Per Tick", 1, 1, 8, 1));
	private final BoolSetting highlight = add(new BoolSetting("Highlight In World", true));
	private final BoolSetting labels = add(new BoolSetting("Labels", true));
	private final BoolSetting listHud = add(new BoolSetting("Show List", true));
	private final NumberSetting listSize = add(new NumberSetting("List Entries", 6, 3, 15, 1));
	private final BoolSetting autoWaypoints = add(new BoolSetting("Auto Waypoints", false));

	// ------------------------------------------------------------------ block knowledge
	/** path -> points per block. Strong signs first, weak ones (which villages/mineshafts also have) low. */
	private static final Map<String, Double> UNNATURAL = new LinkedHashMap<>();
	/** Blocks that should not exist in each dimension. */
	private static final Map<String, Double> WRONG_NETHER = new HashMap<>();
	private static final Map<String, Double> WRONG_END = new HashMap<>();
	private static final Set<String> OVERWORLD_ORES = Set.of("coal_ore", "iron_ore", "copper_ore", "gold_ore",
		"redstone_ore", "lapis_ore", "diamond_ore", "emerald_ore");

	static {
		for (String s : new String[]{"hopper", "dispenser", "dropper", "observer", "piston", "sticky_piston",
			"repeater", "comparator", "tnt", "beacon", "redstone_lamp", "enchanting_table", "anvil", "nether_portal"}) {
			UNNATURAL.put(s, 4.0);
		}
		UNNATURAL.put("ender_chest", 4.0);
		UNNATURAL.put("barrel", 1.5);
		UNNATURAL.put("trapped_chest", 2.0);
		UNNATURAL.put("chest", 0.8);
		UNNATURAL.put("crafting_table", 1.0);
		UNNATURAL.put("furnace", 0.8);
		UNNATURAL.put("blast_furnace", 1.0);
		UNNATURAL.put("smoker", 1.0);
		UNNATURAL.put("powered_rail", 1.5);
		UNNATURAL.put("detector_rail", 1.5);
		UNNATURAL.put("activator_rail", 1.5);
		UNNATURAL.put("rail", 0.3);
		UNNATURAL.put("glass", 0.8);
		UNNATURAL.put("tinted_glass", 2.0);
		UNNATURAL.put("glass_pane", 0.3);
		UNNATURAL.put("sea_lantern", 1.0);
		UNNATURAL.put("oak_sign", 1.0);
		UNNATURAL.put("oak_wall_sign", 1.0);

		for (String s : new String[]{"stone", "deepslate", "grass_block", "dirt", "water", "oak_leaves", "sand"}) {
			WRONG_NETHER.put(s, 2.0);
		}
		for (String s : new String[]{"stone", "deepslate", "grass_block", "dirt", "netherrack", "water"}) {
			WRONG_END.put(s, 2.0);
		}
	}

	private final Map<Block, String> interesting = new HashMap<>();
	private boolean tableBuilt;

	private static final Set<Block> AMETHYST = new HashSet<>();

	// ------------------------------------------------------------------ results
	public static final class Report {
		public final ChunkPos pos;
		public double score;
		public final List<String> reasons = new ArrayList<>();
		public int minY = Integer.MAX_VALUE;
		public int maxY = Integer.MIN_VALUE;
		long scannedTick;
		boolean waypointed;

		Report(ChunkPos pos) {
			this.pos = pos;
		}

		public String summary(int maxReasons) {
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < Math.min(maxReasons, reasons.size()); i++) {
				if (i > 0) {
					sb.append(", ");
				}
				sb.append(reasons.get(i));
			}
			return sb.toString();
		}

		void track(int y) {
			minY = Math.min(minY, y);
			maxY = Math.max(maxY, y);
		}
	}

	private final Map<Long, Report> reports = new HashMap<>();
	private final List<ChunkPos> pending = new ArrayList<>();
	private ClientLevel lastLevel;
	private long tick;

	public SusChunkDetector() {
		super("Sus Chunk Detector", "Flags chunks with unusual growth or player-made blocks.", Category.WORLD);
	}

	// ------------------------------------------------------------------ public API (commands, HUD)
	private List<Report> flaggedCache;
	private long flaggedAt = -100;

	/** Recomputed twice a second at most; the HUD and module list ask for it every frame. */
	public List<Report> flagged() {
		if (flaggedCache != null && tick - flaggedAt < 10) {
			return flaggedCache;
		}
		flaggedAt = tick;
		List<Report> out = new ArrayList<>();
		for (Report r : reports.values()) {
			if (r.score >= threshold.get()) {
				out.add(r);
			}
		}
		out.sort(Comparator.comparingDouble((Report r) -> r.score).reversed());
		flaggedCache = out;
		return out;
	}

	public void clear() {
		flaggedCache = null;
		reports.clear();
		pending.clear();
	}

	@Override
	public String getHudInfo() {
		return String.valueOf(flagged().size());
	}

	@Override
	public void onDisable() {
		clear();
	}

	// ------------------------------------------------------------------ scanning
	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null) {
			return;
		}
		if (!tableBuilt) {
			buildTable();
		}
		tick++;
		if (mc.level != lastLevel) {
			lastLevel = mc.level;
			clear();
			tableBuilt = false;
		}
		if (!tableBuilt) {
			buildTable();
		}

		if (tick % 20 == 1) {
			refreshPending();
		}
		int budget = perTick.intValue();
		long deadline = System.nanoTime() + 3_000_000L; // never spend more than ~3 ms of a tick here
		while (budget-- > 0 && !pending.isEmpty()) {
			ChunkPos cp = pending.remove(0);
			LevelChunk chunk = mc.level.getChunkSource().getChunkNow(cp.x, cp.z);
			if (chunk == null) {
				continue;
			}
			Report r = scan(chunk);
			r.scannedTick = tick;
			reports.put(cp.toLong(), r);
			if (autoWaypoints.get() && r.score >= threshold.get() && !r.waypointed) {
				r.waypointed = true;
				int y = r.minY == Integer.MAX_VALUE ? mc.player.getBlockY() : (r.minY + r.maxY) / 2;
				ModuleManager.INSTANCE.get(Waypoints.class)
					.add("SUS " + cp.x + "," + cp.z, new BlockPos(cp.getMiddleBlockX(), y, cp.getMiddleBlockZ()), 0xFF5050);
			}
			if (System.nanoTime() > deadline) {
				break;
			}
		}
	}

	private void refreshPending() {
		pending.clear();
		int r = radius.intValue();
		int pcx = mc.player.getBlockX() >> 4;
		int pcz = mc.player.getBlockZ() >> 4;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				ChunkPos cp = new ChunkPos(pcx + dx, pcz + dz);
				if (mc.level.getChunkSource().getChunkNow(cp.x, cp.z) == null) {
					continue;
				}
				Report old = reports.get(cp.toLong());
				// Rescan after 2 minutes so edits are picked up.
				if (old == null || tick - old.scannedTick > 2400) {
					pending.add(cp);
				}
			}
		}
		pending.sort(Comparator.comparingInt(cp -> {
			int ddx = cp.x - pcx;
			int ddz = cp.z - pcz;
			return ddx * ddx + ddz * ddz;
		}));
	}

	private void buildTable() {
		tableBuilt = true;
		interesting.clear();
		boolean netherDim = Dim.isNether(mc.level);
		boolean endDim = Dim.isEnd(mc.level);
		for (Block b : BuiltInRegistries.BLOCK) {
			String path = BuiltInRegistries.BLOCK.getKey(b).getPath();
			if (UNNATURAL.containsKey(path) || path.endsWith("shulker_box") || path.endsWith("_concrete")
				|| path.contains("stained_glass") || path.endsWith("_wall_sign") || path.endsWith("_hanging_sign")) {
				interesting.put(b, path);
			}
			// Stone, dirt and so on are only "interesting" where they do not belong; scanning for them in the
			// overworld would make every stone section look interesting and force a full scan of it.
			if ((netherDim && WRONG_NETHER.containsKey(path)) || (endDim && WRONG_END.containsKey(path))) {
				interesting.put(b, path);
			}
			String base = path.startsWith("deepslate_") ? path.substring("deepslate_".length()) : path;
			if (OVERWORLD_ORES.contains(base)) {
				interesting.put(b, path);
			}
		}
		AMETHYST.add(Blocks.AMETHYST_CLUSTER);
		AMETHYST.add(Blocks.BUDDING_AMETHYST);
		AMETHYST.add(Blocks.LARGE_AMETHYST_BUD);
		AMETHYST.add(Blocks.MEDIUM_AMETHYST_BUD);
		AMETHYST.add(Blocks.SMALL_AMETHYST_BUD);
		for (Block b : AMETHYST) {
			interesting.put(b, BuiltInRegistries.BLOCK.getKey(b).getPath());
		}
		interesting.put(Blocks.KELP, "kelp");
	}

	private Report scan(LevelChunk chunk) {
		ClientLevel level = mc.level;
		ChunkPos cp = chunk.getPos();
		Report report = new Report(cp);

		boolean overworld = Dim.isOverworld(level);
		boolean nether = Dim.isNether(level);
		boolean end = Dim.isEnd(level);

		int minY = level.getMinY();
		int[] surf = new int[256];
		for (int x = 0; x < 16; x++) {
			for (int z = 0; z < 16; z++) {
				surf[z * 16 + x] = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
			}
		}

		Map<String, int[]> counts = new HashMap<>(); // label key -> {count}
		int clusters = 0, budding = 0;
		int tallKelp = 0, agedKelp = 0, maxKelp = 0;
		int storage = 0;
		int wrongDim = 0;
		int wrongDepth = 0;

		LevelChunkSection[] sections = chunk.getSections();
		for (int i = 0; i < sections.length; i++) {
			LevelChunkSection section = sections[i];
			if (section == null || section.hasOnlyAir() || !section.maybeHas(s -> interesting.containsKey(s.getBlock()))) {
				continue;
			}
			int baseY = minY + i * 16;
			for (int x = 0; x < 16; x++) {
				for (int y = 0; y < 16; y++) {
					for (int z = 0; z < 16; z++) {
						BlockState state = section.getBlockState(x, y, z);
						Block block = state.getBlock();
						String path = interesting.get(block);
						if (path == null) {
							continue;
						}
						int wy = baseY + y;
						boolean ug = wy < surf[z * 16 + x] - 4;
						if (ug && !underground.get() || !ug && !surface.get()) {
							continue;
						}
						report.track(wy);

						if (block == Blocks.AMETHYST_CLUSTER) {
							clusters++;
							continue;
						}
						if (block == Blocks.BUDDING_AMETHYST) {
							budding++;
							continue;
						}
						if (AMETHYST.contains(block)) {
							continue;
						}
						if (block == Blocks.KELP) {
							int h = kelpHeight(level, cp.getMinBlockX() + x, wy, cp.getMinBlockZ() + z);
							maxKelp = Math.max(maxKelp, h);
							if (h >= kelpMin.intValue()) {
								tallKelp++;
							}
							if (state.getValue(BlockStateProperties.AGE_25) >= 25) {
								agedKelp++;
							}
							continue;
						}

						// dimension / depth checks
						if (nether && WRONG_NETHER.containsKey(path)) {
							wrongDim++;
							continue;
						}
						if (end && WRONG_END.containsKey(path)) {
							wrongDim++;
							continue;
						}
						if (overworld && path.endsWith("_ore")) {
							boolean deep = path.startsWith("deepslate_");
							if (!deep && wy < -1 || deep && wy > 9) {
								wrongDepth++;
							}
							continue;
						}
						if (!UNNATURAL.containsKey(path) && !path.endsWith("shulker_box") && !path.endsWith("_concrete")
							&& !path.contains("stained_glass") && !path.endsWith("_wall_sign") && !path.endsWith("_hanging_sign")) {
							continue;
						}

						String key = path + (ug ? "|ug" : "|surf");
						counts.computeIfAbsent(key, k -> new int[1])[0]++;
						if (path.equals("chest") || path.equals("barrel") || path.equals("hopper")
							|| path.equals("trapped_chest") || path.endsWith("shulker_box")) {
							storage++;
						}
					}
				}
			}
		}

		Map<String, Double> parts = new LinkedHashMap<>();

		// Amethyst
		if (clusters >= amethystMin.intValue()) {
			double pts = Math.min(30, (clusters - amethystMin.intValue() + 1) * 2.0);
			parts.merge("amethyst clusters x" + clusters, pts, Double::sum);
		}
		if (clusters > 0 && budding == 0) {
			parts.merge("clusters with no budding amethyst", 8.0 + Math.min(10, clusters), Double::sum);
		}
		// Kelp
		if (tallKelp > 0) {
			parts.merge("tall kelp x" + tallKelp + " (max " + maxKelp + ")", Math.min(25, tallKelp * 4.0), Double::sum);
		}
		if (agedKelp > 0) {
			parts.merge("fully aged kelp x" + agedKelp, Math.min(20, agedKelp * 2.0), Double::sum);
		}
		// Player-made blocks
		double unnatural = 0;
		for (Map.Entry<String, int[]> e : counts.entrySet()) {
			String[] split = e.getKey().split("\\|");
			String path = split[0];
			boolean ug = split[1].equals("ug");
			double w = weightOf(path);
			double pts = Math.min(15, e.getValue()[0] * w * (ug ? 1.0 : 0.6));
			if (pts >= 1) {
				parts.merge(path.replace('_', ' ') + " x" + e.getValue()[0] + (ug ? " underground" : " surface"), pts, Double::sum);
				unnatural += pts;
			}
		}
		if (storage >= 6) {
			parts.merge("storage cluster x" + storage, Math.min(25, storage * 1.5), Double::sum);
		}
		if (wrongDim > 0) {
			parts.merge("blocks wrong for dimension x" + wrongDim, Math.min(20, wrongDim * 2.0), Double::sum);
		}
		if (wrongDepth > 0) {
			parts.merge("ore at wrong depth x" + wrongDepth, Math.min(20, wrongDepth * 2.0), Double::sum);
		}

		double total = 0;
		for (double v : parts.values()) {
			total += v;
		}
		report.score = Math.min(100, total);
		parts.entrySet().stream()
			.sorted(Map.Entry.<String, Double>comparingByValue().reversed())
			.forEach(e -> report.reasons.add(e.getKey()));
		return report;
	}

	private static double weightOf(String path) {
		Double w = UNNATURAL.get(path);
		if (w != null) {
			return w;
		}
		if (path.endsWith("shulker_box")) {
			return 4.0;
		}
		if (path.endsWith("_concrete")) {
			return 1.5;
		}
		return 0.8;
	}

	private static int kelpHeight(ClientLevel level, int x, int y, int z) {
		int h = 1;
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y - 1, z);
		while (h < 40 && level.getBlockState(p).is(Blocks.KELP_PLANT)) {
			h++;
			p.move(0, -1, 0);
		}
		return h;
	}

	// ------------------------------------------------------------------ drawing
	@Override
	public void onRender3D(float partialTick) {
		if (!highlight.get() || mc.player == null) {
			return;
		}
		double thr = threshold.get();
		double maxDist = (radius.intValue() + 1) * 16.0;
		for (Report r : reports.values()) {
			if (r.score < thr || r.minY == Integer.MAX_VALUE) {
				continue;
			}
			double cx = r.pos.getMiddleBlockX();
			double cz = r.pos.getMiddleBlockZ();
			if (Math.abs(cx - mc.player.getX()) > maxDist || Math.abs(cz - mc.player.getZ()) > maxDist) {
				continue;
			}
			int color = scoreColor(r.score, thr);
			AABB box = new AABB(r.pos.getMinBlockX(), r.minY, r.pos.getMinBlockZ(),
				r.pos.getMaxBlockX() + 1, r.maxY + 1, r.pos.getMaxBlockZ() + 1);
			RenderUtil.filledBox(box, color, 28);
			RenderUtil.outlineBox(box, color, 220);
		}
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		if (mc.player == null) {
			return;
		}
		List<Report> flagged = flagged();
		double thr = threshold.get();

		if (labels.get()) {
			for (Report r : flagged) {
				if (r.minY == Integer.MAX_VALUE) {
					continue;
				}
				Vec3 at = new Vec3(r.pos.getMiddleBlockX() + 0.5, (r.minY + r.maxY) / 2.0 + 1, r.pos.getMiddleBlockZ() + 0.5);
				double[] s = ScreenProjector.project(at, partialTick);
				if (s == null || s[2] > (radius.intValue() + 1) * 16.0 * 1.5) {
					continue;
				}
				String text = "SUS " + Math.round(r.score) + "  " + r.summary(2);
				int w = mc.font.width(text);
				int x = (int) s[0] - w / 2;
				int y = (int) s[1] - 4;
				g.fill(x - 3, y - 2, x + w + 3, y + 10, 0xAA000000);
				g.drawString(mc.font, text, x, y, 0xFF000000 | scoreColor(r.score, thr), false);
			}
		}

		if (listHud.get() && !flagged.isEmpty()) {
			int n = Math.min(listSize.intValue(), flagged.size());
			int y = 40;
			g.drawString(mc.font, "Sus chunks (" + flagged.size() + ")", 8, y, 0xFFE8EAF0, true);
			y += 12;
			for (int i = 0; i < n; i++) {
				Report r = flagged.get(i);
				String line = Math.round(r.score) + "  [" + r.pos.getMiddleBlockX() + ", " + r.pos.getMiddleBlockZ() + "]  " + r.summary(1);
				g.drawString(mc.font, line, 8, y, 0xFF000000 | scoreColor(r.score, thr), true);
				y += 10;
			}
		}
	}

	private static int scoreColor(double score, double threshold) {
		double t = Math.max(0, Math.min(1, (score - threshold) / (threshold * 2)));
		int r = 255;
		int gr = (int) (220 - 180 * t);
		return (r << 16) | (gr << 8) | 0x30;
	}
}
