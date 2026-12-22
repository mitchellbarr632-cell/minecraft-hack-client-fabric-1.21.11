package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.module.ModuleManager;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.ModeSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;

/** Draws your own crosshair. Registered over the vanilla one in PersonalClient. */
public class CustomCrosshair extends Module {
	private final ModeSetting style = add(new ModeSetting("Style", "Cross", "Cross", "Dot", "Circle", "Cross + Dot"));
	private final NumberSetting size = add(new NumberSetting("Size", 5, 1, 20, 1));
	private final NumberSetting gap = add(new NumberSetting("Gap", 2, 0, 10, 1));
	private final NumberSetting thick = add(new NumberSetting("Thickness", 1, 1, 4, 1));
	private final ColorSetting color = add(new ColorSetting("Color", 0xFF4FA3));
	private final BoolSetting hideVanilla = add(new BoolSetting("Hide Vanilla", true));

	public CustomCrosshair() {
		super("Custom Crosshair", "Replaces the crosshair with your own.", Category.MISC);
	}

	/** Called by the HUD hook. Returns true if the vanilla crosshair should be skipped. */
	public static boolean draw(GuiGraphics g) {
		CustomCrosshair c = ModuleManager.INSTANCE.get(CustomCrosshair.class);
		if (!c.isEnabled()) {
			return false;
		}
		c.render(g);
		return c.hideVanilla.get();
	}

	private void render(GuiGraphics g) {
		int cx = g.guiWidth() / 2;
		int cy = g.guiHeight() / 2;
		int col = 0xFF000000 | color.get();
		int t = thick.intValue();
		int s = size.intValue();
		int gp = gap.intValue();
		int half = t / 2;
		String st = style.get();
		if (st.equals("Cross") || st.equals("Cross + Dot")) {
			g.fill(cx - gp - s, cy - half, cx - gp, cy - half + t, col);
			g.fill(cx + gp, cy - half, cx + gp + s, cy - half + t, col);
			g.fill(cx - half, cy - gp - s, cx - half + t, cy - gp, col);
			g.fill(cx - half, cy + gp, cx - half + t, cy + gp + s, col);
		}
		if (st.equals("Dot") || st.equals("Cross + Dot")) {
			g.fill(cx - half - 1, cy - half - 1, cx - half + t + 1, cy - half + t + 1, col);
		}
		if (st.equals("Circle")) {
			int r = s + gp;
			for (int i = 0; i < 48; i++) {
				double a = i * Math.PI * 2 / 48;
				int px = cx + (int) Math.round(Math.cos(a) * r);
				int py = cy + (int) Math.round(Math.sin(a) * r);
				g.fill(px - half, py - half, px - half + t, py - half + t, col);
			}
		}
	}
}
