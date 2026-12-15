package com.personal.client.module.world;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Listens to the sound packets the server sends and shows where noises came from: block breaking
 * (someone mining), placing, chests and doors opening, explosions, players and mobs.
 * The server only sends sounds that are close to you, so this works within roughly 16-64 blocks.
 */
public class SoundDetector extends Module {
	private static final String[] COMPASS = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};

	private final NumberSetting seconds = addPinned(new NumberSetting("Show For (sec)", 8, 2, 30, 1));
	private final BoolSetting breaking = add(new BoolSetting("Block Breaking", true));
	private final BoolSetting placing = add(new BoolSetting("Block Placing", true));
	private final BoolSetting containers = add(new BoolSetting("Chests / Barrels", true));
	private final BoolSetting doors = add(new BoolSetting("Doors / Gates", true));
	private final BoolSetting explosions = add(new BoolSetting("Explosions", true));
	private final BoolSetting players = add(new BoolSetting("Players", true));
	private final BoolSetting mobs = add(new BoolSetting("Mobs", false));
	private final BoolSetting markers = add(new BoolSetting("Boxes In World", true));
	private final BoolSetting list = add(new BoolSetting("List On Screen", true));

	private record Hit(double x, double y, double z, String label, int color, long time) {
	}

	private static final List<Hit> HITS = new ArrayList<>();
	private static volatile boolean on;

	public SoundDetector() {
		super("Sound Detector", "Shows where nearby sounds came from (mining, chests, doors...).", Category.WORLD);
	}

	@Override
	public void onEnable() {
		on = true;
	}

	@Override
	public void onDisable() {
		on = false;
		synchronized (HITS) {
			HITS.clear();
		}
	}

	/** Called from the packet mixin on the game thread with the sound's name text and position. */
	public static void onSound(String soundText, double x, double y, double z) {
		if (!on) {
			return;
		}
		SoundDetector self = com.personal.client.module.ModuleManager.INSTANCE.get(SoundDetector.class);
		self.accept(soundText.toLowerCase(Locale.ROOT), x, y, z);
	}

	private void accept(String s, double x, double y, double z) {
		String label;
		int color;
		if (s.contains("ambient") || s.contains("music") || s.contains("weather") || s.contains("ui.")) {
			return;
		}
		if (s.contains("explode") || s.contains("explosion")) {
			if (!explosions.get()) {
				return;
			}
			label = "Explosion";
			color = 0xFF5A1F;
		} else if (s.contains("chest") || s.contains("barrel") || s.contains("shulker_box")) {
			if (!containers.get()) {
				return;
			}
			label = "Container";
			color = 0xFFC83D;
		} else if (s.contains("door") || s.contains("fence_gate")) {
			if (!doors.get()) {
				return;
			}
			label = "Door";
			color = 0x4DD2FF;
		} else if (s.contains("block.") && s.contains(".break")) {
			if (!breaking.get()) {
				return;
			}
			label = "Mining";
			color = 0xFF4D4D;
		} else if (s.contains("block.") && s.contains(".place")) {
			if (!placing.get()) {
				return;
			}
			label = "Placing";
			color = 0x7CFF7C;
		} else if (s.contains("entity.player")) {
			if (!players.get()) {
				return;
			}
			label = "Player";
			color = 0xFF55FF;
		} else if (s.contains("entity.")) {
			if (!mobs.get()) {
				return;
			}
			label = "Mob";
			color = 0xB0B0B0;
		} else {
			return;
		}
		long now = System.currentTimeMillis();
		synchronized (HITS) {
			// Skip repeats of the same thing in the same place within half a second.
			for (Hit h : HITS) {
				if (h.label.equals(label) && now - h.time < 500
					&& Math.abs(h.x - x) < 1.5 && Math.abs(h.y - y) < 1.5 && Math.abs(h.z - z) < 1.5) {
					return;
				}
			}
			HITS.add(new Hit(x, y, z, label, color, now));
			while (HITS.size() > 24) {
				HITS.remove(0);
			}
		}
	}

	private List<Hit> live() {
		long cutoff = System.currentTimeMillis() - (long) (seconds.get() * 1000);
		List<Hit> out = new ArrayList<>();
		synchronized (HITS) {
			HITS.removeIf(h -> h.time < cutoff);
			out.addAll(HITS);
		}
		return out;
	}

	@Override
	public void onRender3D(float partialTick) {
		if (!markers.get()) {
			return;
		}
		for (Hit h : live()) {
			AABB box = new AABB(h.x, h.y, h.z, h.x, h.y, h.z).inflate(0.5);
			RenderUtil.outlineBox(box, h.color, 255);
			RenderUtil.filledBox(box, h.color, 40);
		}
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		if (!list.get() || mc.player == null) {
			return;
		}
		List<Hit> hits = live();
		if (hits.isEmpty()) {
			return;
		}
		int cx = g.guiWidth() / 2;
		int y = 22;
		int shown = 0;
		for (int i = hits.size() - 1; i >= 0 && shown < 6; i--, shown++) {
			Hit h = hits.get(i);
			double dx = h.x - mc.player.getX();
			double dz = h.z - mc.player.getZ();
			double dist = Math.sqrt(dx * dx + (h.y - mc.player.getY()) * (h.y - mc.player.getY()) + dz * dz);
			int idx = (int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4));
			String dir = COMPASS[((idx % 8) + 8) % 8];
			String line = h.label + "  " + Math.round(dist) + "m  " + dir
				+ "  (" + Math.round(h.x) + " " + Math.round(h.y) + " " + Math.round(h.z) + ")";
			int w = mc.font.width(line);
			g.fill(cx - w / 2 - 5, y, cx + w / 2 + 5, y + 12, 0x99000000);
			g.fill(cx - w / 2 - 5, y, cx - w / 2 - 3, y + 12, 0xFF000000 | h.color);
			g.drawString(mc.font, line, cx - w / 2, y + 2, 0xFFE8EAF0, false);
			y += 13;
		}
	}
}
