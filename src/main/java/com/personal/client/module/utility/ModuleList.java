package com.personal.client.module.utility;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.module.ModuleManager;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Top-right "SUSCLIENT" title with the list of active modules underneath, longest first. */
public class ModuleList extends Module {
	public ModuleList() {
		super("Module List", "SUSCLIENT title and active modules, top right.", Category.CLIENT);
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		List<String> labels = new ArrayList<>();
		for (Module m : ModuleManager.INSTANCE.modules) {
			if (m == this || !m.isEnabled()) {
				continue;
			}
			String info = m.getHudInfo();
			labels.add(info == null ? m.name : m.name + " §7" + info);
		}
		labels.sort(Comparator.comparingInt((String s) -> mc.font.width(s)).reversed());

		int right = g.guiWidth() - 4;
		int y = 4;

		String title = "SUSCLIENT";
		int tw = mc.font.width(title);
		g.fill(right - tw - 10, y, right, y + 13, 0xAA000000);
		g.fill(right - 2, y, right, y + 13, 0xFF6C8CFF);
		g.drawString(mc.font, title, right - tw - 6, y + 3, 0xFF8FA8FF, true);
		y += 14;

		for (String s : labels) {
			int w = mc.font.width(s);
			g.fill(right - w - 8, y, right, y + 11, 0x99000000);
			g.fill(right - 2, y, right, y + 11, 0xFF6C8CFF);
			g.drawString(mc.font, s, right - w - 5, y + 2, 0xFFE8EAF0, false);
			y += 11;
		}
	}
}
