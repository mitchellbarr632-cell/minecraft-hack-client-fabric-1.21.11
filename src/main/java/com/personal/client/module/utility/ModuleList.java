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

/** Minimal top-right list: small SUSCLIENT title, then active modules with a thin accent line. */
public class ModuleList extends Module {
	private static final float S = 0.8f;
	private static final int ROW_H = 10;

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
		g.drawString(mc.font, c, 0, 0, color, true);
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

		int accent = Theme.argb();
		int right = g.guiWidth() - 6;
		int top = 5;
		int titleH = ROW_H + 2;

		String title = "SUSCLIENT";
		Component boldTitle = Component.literal(title).withStyle(ChatFormatting.BOLD);
		int titleW = (int) Math.ceil(mc.font.width(boldTitle) * S);
		// bold text is wider; line its right edge up with the module names
		draw(g, boldTitle, right - titleW, top, accent);

		int y = top + titleH;
		for (String[] r : rows) {
			String full = r[1].isEmpty() ? r[0] : r[0] + " " + r[1];
			int tx = right - width(full);
			draw(g, Component.literal(r[0]), tx, y, 0xFFEDEDF2);
			if (!r[1].isEmpty()) {
				draw(g, Component.literal(r[1]), tx + width(r[0] + " "), y, 0xFF86868F);
			}
			y += ROW_H;
		}
	}
}
