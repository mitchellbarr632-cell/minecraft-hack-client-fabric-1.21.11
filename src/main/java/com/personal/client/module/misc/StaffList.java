package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.GhostPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.List;

/** Small on-screen list of players that are in spectator mode (how most servers hide staff). */
public class StaffList extends Module {
	private final List<String> lines = new ArrayList<>();
	private int ticks;

	public StaffList() {
		super("Staff List", "Lists spectators you can see, and how many are on the server.", Category.MISC);
	}

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || ticks++ % 10 != 0) {
			return;
		}
		lines.clear();
		for (Player p : mc.level.players()) {
			if (p != mc.player && !(p instanceof GhostPlayer) && p.isSpectator()) {
				lines.add(p.getName().getString() + "  (nearby)");
			}
		}
		if (mc.getConnection() != null) {
			int count = 0;
			for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
				if (info.getGameMode() == GameType.SPECTATOR) {
					count++;
				}
			}
			if (count > 0) {
				lines.add(count + " in spectator on server");
			}
		}
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		int y = g.guiHeight() / 2 - 20;
		int x = g.guiWidth() - 6;
		String head = "Staff";
		g.drawString(mc.font, head, x - mc.font.width(head), y, 0xFFFF6B8A, true);
		y += 11;
		if (lines.isEmpty()) {
			String none = "none seen";
			g.drawString(mc.font, none, x - mc.font.width(none), y, 0xFF8A8A8A, true);
			return;
		}
		for (String s : lines) {
			g.drawString(mc.font, s, x - mc.font.width(s), y, 0xFFE8E8E8, true);
			y += 10;
		}
	}
}
