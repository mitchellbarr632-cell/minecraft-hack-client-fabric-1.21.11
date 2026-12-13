package com.personal.client.module.utility;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.util.Dim;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Bottom-left readout: position, facing, chunk, and the matching Nether/Overworld position. */
public class CoordsHud extends Module {
	private final BoolSetting chunk = add(new BoolSetting("Show Chunk", true));
	private final BoolSetting other = add(new BoolSetting("Show Nether/Overworld", true));

	public CoordsHud() {
		super("Coordinates", "Coordinates and chunk info HUD.", Category.UTILITY);
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		int x = mc.player.getBlockX();
		int y = mc.player.getBlockY();
		int z = mc.player.getBlockZ();

		List<String> lines = new ArrayList<>();
		lines.add("XYZ  " + x + " / " + y + " / " + z);
		lines.add("Facing  " + mc.player.getDirection().getName());
		if (chunk.get()) {
			lines.add("Chunk  " + (x >> 4) + ", " + (z >> 4) + "   in-chunk " + (x & 15) + ", " + (z & 15));
		}
		if (other.get()) {
			if (Dim.isOverworld(mc.level)) {
				lines.add("Nether  " + (x / 8) + " / " + (z / 8));
			} else if (Dim.isNether(mc.level)) {
				lines.add("Overworld  " + (x * 8) + " / " + (z * 8));
			}
		}

		int h = lines.size() * 11 + 6;
		int w = 0;
		for (String s : lines) {
			w = Math.max(w, mc.font.width(s));
		}
		int bx = 4;
		int by = g.guiHeight() - h - 4;
		g.fill(bx, by, bx + w + 10, by + h, 0x99000000);
		g.fill(bx, by, bx + 2, by + h, 0xFF6C8CFF);
		int ty = by + 4;
		for (String s : lines) {
			g.drawString(mc.font, s, bx + 6, ty, 0xFFE8EAF0, false);
			ty += 11;
		}
	}
}
