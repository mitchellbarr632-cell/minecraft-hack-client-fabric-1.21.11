package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.ScreenProjector;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** 2D name labels with health and distance, drawn over every player in range. */
public class Nametags extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 128, 16, 256, 1));
	private final BoolSetting health = add(new BoolSetting("Show Health", true));
	private final BoolSetting distance = add(new BoolSetting("Show Distance", true));

	public Nametags() {
		super("Nametags", "Readable name, health and distance labels.", Category.MISC);
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		double r2 = range.get() * range.get();
		for (Player p : mc.level.players()) {
			if (p instanceof com.personal.client.render.GhostPlayer || p == mc.player || p == mc.getCameraEntity() || p.distanceToSqr(mc.player) > r2) {
				continue;
			}
			Vec3 at = p.getPosition(partialTick).add(0, p.getBbHeight() + 0.45, 0);
			double[] s = ScreenProjector.project(at, partialTick);
			if (s == null) {
				continue;
			}
			StringBuilder sb = new StringBuilder(p.getName().getString());
			if (health.get()) {
				sb.append("  ").append(Math.round(p.getHealth() + p.getAbsorptionAmount())).append("hp");
			}
			if (distance.get()) {
				sb.append("  ").append(Math.round(s[2])).append("m");
			}
			String text = sb.toString();
			int w = mc.font.width(text);
			int x = (int) s[0] - w / 2;
			int y = (int) s[1] - 5;
			g.fill(x - 3, y - 2, x + w + 3, y + 10, 0x99000000);
			g.drawString(mc.font, text, x, y, healthColor(p), false);
		}
	}

	private static int healthColor(Player p) {
		float f = p.getHealth() / Math.max(1f, p.getMaxHealth());
		if (f > 0.66f) {
			return 0xFF7CFF7C;
		}
		if (f > 0.33f) {
			return 0xFFFFD040;
		}
		return 0xFFFF5050;
	}
}
