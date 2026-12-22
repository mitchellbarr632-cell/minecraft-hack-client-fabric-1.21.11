package com.personal.client.module.utility;

import com.personal.client.gui.Theme;
import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.module.ModuleManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Top-right panel in the same style as the menu: SUSCLIENT header, active modules underneath. */
public class ModuleList extends Module {
	private static final float S = 0.8f;
	private static final int HEAD_H = 15;
	private static final int ROW_H = 12;

	public ModuleList() {
		super("Module List", "SUSCLIENT title and active modules, top right.", Category.CLIENT);
	}

	private int width(String s) {
		return (int) Math.ceil(mc.font.width(s) * S);
	}

	private void draw(GuiGraphics g, Component c, int x, int y, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(S, S);
		g.drawString(mc.font, c, 0, 0, color, false);
		g.pose().popMatrix();
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		List<String[]> rows = new ArrayList<>();
		for (Module m : ModuleManager.INSTANCE.modules) {
			if (m == this || !m.isEnabled()) {
				continue;
			}
			String info = m.getHudInfo();
			rows.add(new String[] {m.name.toUpperCase(Locale.ROOT), info == null ? "" : info.toUpperCase(Locale.ROOT)});
		}
		rows.sort(Comparator.comparingInt((String[] r) -> width(r[0] + (r[1].isEmpty() ? "" : " " + r[1]))).reversed());

		String title = "SUSCLIENT";
		int w = width(title) + 22;
		for (String[] r : rows) {
			w = Math.max(w, width(r[0] + (r[1].isEmpty() ? "" : " " + r[1])) + 14);
		}
		int accent = Theme.argb();
		int x1 = g.guiWidth() - 4;
		int x0 = x1 - w;
		int y0 = 4;
		int h = HEAD_H + rows.size() * ROW_H + (rows.isEmpty() ? 0 : 2);

		g.fill(x0, y0, x1, y0 + h, 0xE80F0F14);
		// outline in the accent colour, like the menu panels
		int line = Theme.withAlpha(90);
		g.fill(x0, y0, x1, y0 + 1, line);
		g.fill(x0, y0 + h - 1, x1, y0 + h, line);
		g.fill(x0, y0, x0 + 1, y0 + h, line);
		g.fill(x1 - 1, y0, x1, y0 + h, line);

		g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + HEAD_H, 0xF0181820);
		g.fill(x0 + 1, y0 + HEAD_H - 1, x1 - 1, y0 + HEAD_H, Theme.withAlpha(150));
		draw(g, Component.literal(title).withStyle(ChatFormatting.BOLD), x1 - 8 - width(title), y0 + 4, accent);

		int y = y0 + HEAD_H;
		for (String[] r : rows) {
			g.fill(x0 + 1, y, x0 + 3, y + ROW_H, accent);
			g.fill(x0 + 3, y, x1 - 1, y + ROW_H, Theme.withAlpha(36));
			String full = r[1].isEmpty() ? r[0] : r[0] + " " + r[1];
			int tx = x1 - 7 - width(full);
			draw(g, Component.literal(r[0]), tx, y + 3, 0xFFEDEDF2);
			if (!r[1].isEmpty()) {
				draw(g, Component.literal(r[1]), tx + width(r[0] + " "), y + 3, 0xFF86868F);
			}
			y += ROW_H;
		}
	}
}
