package com.personal.client.module.world;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.GhostPlayer;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.InvUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Spectators are how most servers hide staff. This watches for players in spectator mode near you
 * (and optionally anywhere in the tab list) and flashes a big warning in the middle of the screen,
 * a bit like the Elder Guardian curse, with its sound.
 */
public class StaffDetector extends Module {
	private final NumberSetting range = addPinned(new NumberSetting("Range", 128, 16, 512, 8));
	private final BoolSetting tabList = add(new BoolSetting("Also Check Tab List", true));
	private final BoolSetting sound = add(new BoolSetting("Alert Sound", true));
	private final BoolSetting chat = add(new BoolSetting("Chat Message", true));
	private final NumberSetting alertSeconds = add(new NumberSetting("Popup Seconds", 4, 1, 10, 1));

	private Set<String> known = new HashSet<>();
	private int lastTabCount;
	private int ticks;
	private long alertUntil;
	private long alertStart;
	private String alertTitle = "";
	private String alertLine = "";

	public StaffDetector() {
		super("Staff Detector", "Warns when a spectator is nearby.", Category.WORLD);
	}

	@Override
	public void onEnable() {
		known = new HashSet<>();
		lastTabCount = 0;
		ticks = 0;
	}

	@Override
	public String getHudInfo() {
		return known.isEmpty() ? null : known.size() + " near";
	}

	/** Used by /sus alert to preview the popup. */
	public void test() {
		setEnabled(true);
		trigger("STAFF NEARBY", "Test alert");
	}

	private void trigger(String title, String line) {
		alertTitle = title;
		alertLine = line;
		alertStart = System.currentTimeMillis();
		alertUntil = alertStart + (long) (alertSeconds.get() * 1000);
		if (sound.get() && mc.level != null && mc.player != null) {
			mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
				SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.MASTER, 1.0f, 1.0f, false);
		}
		if (chat.get()) {
			InvUtil.message(title + ": " + line);
		}
	}

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || ticks++ % 10 != 0 || mc.player.isSpectator()) {
			return;
		}
		double r2 = range.get() * range.get();
		Set<String> now = new TreeSet<>();
		for (Player p : mc.level.players()) {
			if (p == mc.player || p instanceof GhostPlayer) {
				continue;
			}
			if (p.isSpectator() && p.distanceToSqr(mc.player) <= r2) {
				now.add(p.getName().getString());
			}
		}
		Set<String> fresh = new TreeSet<>(now);
		fresh.removeAll(known);
		known = now;
		if (!fresh.isEmpty()) {
			trigger("STAFF NEARBY", String.join(", ", fresh) + " is in spectator mode");
			return;
		}
		if (tabList.get() && mc.getConnection() != null) {
			int count = 0;
			for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
				if (info.getGameMode() == GameType.SPECTATOR) {
					count++;
				}
			}
			if (count > lastTabCount) {
				trigger("SPECTATOR ONLINE", count + " player(s) in spectator mode on the server");
			}
			lastTabCount = count;
		}
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		long now = System.currentTimeMillis();
		if (now >= alertUntil) {
			return;
		}
		double total = Math.max(1, alertUntil - alertStart);
		double t = (now - alertStart) / total; // 0..1
		double fade = t < 0.15 ? t / 0.15 : (t > 0.7 ? (1 - t) / 0.3 : 1.0);
		int a = (int) (255 * Math.max(0, Math.min(1, fade)));
		int w = g.guiWidth();
		int h = g.guiHeight();

		// Red wash over the whole screen
		g.fill(0, 0, w, h, ((int) (a * 0.35) << 24) | 0x990000);

		// A staring eye, shaking slightly
		int shake = (int) (Math.sin(now / 35.0) * 2);
		int cx = w / 2 + shake;
		int cy = h / 2 - 28;
		int col = a << 24;
		g.fill(cx - 44, cy - 24, cx + 44, cy + 24, col | 0x4A5A66);
		g.fill(cx - 38, cy - 18, cx + 38, cy + 18, col | 0xD8D8D8);
		g.fill(cx - 14, cy - 14, cx + 14, cy + 14, col | 0xC81818);
		g.fill(cx - 5, cy - 14, cx + 5, cy + 14, col | 0x101010);
		g.fill(cx - 44, cy - 28, cx - 36, cy - 24, col | 0x4A5A66);
		g.fill(cx + 36, cy - 28, cx + 44, cy - 24, col | 0x4A5A66);

		String title = alertTitle;
		int tw = mc.font.width(title);
		g.drawString(mc.font, title, w / 2 - tw / 2, cy + 36, (a << 24) | 0xFF4040, true);
		int lw = mc.font.width(alertLine);
		g.drawString(mc.font, alertLine, w / 2 - lw / 2, cy + 50, (a << 24) | 0xFFFFFF, true);
	}
}
