package com.personal.client.module.donut;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * DonutSMP: big on-screen text when someone pays you. The bigger the amount, the bigger the text.
 * Payments under the minimum (100K by default) are ignored.
 */
public class PayAlert extends Module {
	private final NumberSetting minK = add(new NumberSetting("Min Amount (K)", 100, 100, 5000, 50));
	private final BoolSetting showName = add(new BoolSetting("Show Sender", true));

	private static final Pattern PAID = Pattern.compile("(?i)(?:paid|sent|gave)\\s+you");
	private static final Pattern AMOUNT = Pattern.compile("\\$\\s*(\\d[\\d,]*(?:\\.\\d+)?)\\s*([kKmMbBtT]?)");
	private static final long LIFE_MS = 4000;

	private record Popup(String text, String sender, float scale, long born) {
	}

	private final List<Popup> popups = new ArrayList<>();

	public PayAlert() {
		super("Pay Alert", "DonutSMP: large text on screen when you get paid 100K or more.", Category.MISC);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			if (isEnabled()) {
				handle(message.getString());
			}
		});
	}

	private void handle(String raw) {
		Matcher p = PAID.matcher(raw);
		if (!p.find()) {
			return;
		}
		Matcher a = AMOUNT.matcher(raw);
		if (!a.find(p.end())) {
			return;
		}
		double value;
		try {
			value = Double.parseDouble(a.group(1).replace(",", ""));
		} catch (NumberFormatException e) {
			return;
		}
		value *= switch (a.group(2).toLowerCase(Locale.ROOT)) {
			case "k" -> 1e3;
			case "m" -> 1e6;
			case "b" -> 1e9;
			case "t" -> 1e12;
			default -> 1;
		};
		if (value < minK.get() * 1000.0) {
			return;
		}
		String sender = raw.substring(0, p.start()).trim();
		int space = sender.lastIndexOf(' ');
		if (space >= 0) {
			sender = sender.substring(space + 1);
		}
		// 100K -> 2x, 1M -> ~3.2x, 10M -> ~4.4x, 1B -> ~6.8x (capped at 8x)
		float scale = (float) Math.min(8.0, 2.0 + 1.2 * Math.log10(value / 100_000.0));
		synchronized (popups) {
			popups.add(new Popup("+$" + format(value), sender, scale, System.currentTimeMillis()));
			if (popups.size() > 4) {
				popups.remove(0);
			}
		}
	}

	private static String format(double v) {
		if (v >= 1e9) {
			return trim(v / 1e9) + "B";
		}
		if (v >= 1e6) {
			return trim(v / 1e6) + "M";
		}
		return trim(v / 1e3) + "K";
	}

	private static String trim(double d) {
		String s = String.format(Locale.ROOT, "%.2f", d);
		s = s.contains(".") ? s.replaceAll("0+$", "").replaceAll("\\.$", "") : s;
		return s;
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		long now = System.currentTimeMillis();
		List<Popup> live;
		synchronized (popups) {
			popups.removeIf(p -> now - p.born() > LIFE_MS);
			live = new ArrayList<>(popups);
		}
		int cx = g.guiWidth() / 2;
		int y = g.guiHeight() / 5;
		for (Popup p : live) {
			double age = (now - p.born()) / (double) LIFE_MS;
			int alpha = (int) (255 * (age < 0.75 ? 1.0 : 1.0 - (age - 0.75) / 0.25));
			alpha = Math.max(8, Math.min(255, alpha));
			float rise = (float) (age * 14);
			int color = (alpha << 24) | 0x55FF7A;
			int w = mc.font.width(p.text());
			g.pose().pushMatrix();
			g.pose().translate(cx, y - rise);
			g.pose().scale(p.scale(), p.scale());
			g.drawString(mc.font, p.text(), -w / 2, 0, color, true);
			g.pose().popMatrix();
			int used = (int) (9 * p.scale()) + 4;
			if (showName.get() && !p.sender().isEmpty()) {
				String from = "from " + p.sender();
				int fw = mc.font.width(from);
				g.pose().pushMatrix();
				g.pose().translate(cx, y - rise + used);
				g.pose().scale(1.1f, 1.1f);
				g.drawString(mc.font, from, -fw / 2, 0, (alpha << 24) | 0xDDDDDD, true);
				g.pose().popMatrix();
				used += 14;
			}
			y += used + 6;
		}
	}
}
