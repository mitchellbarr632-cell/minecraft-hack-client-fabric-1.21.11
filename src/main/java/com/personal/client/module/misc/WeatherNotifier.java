package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.util.InvUtil;

/** Tells you in chat when rain or thunder starts or stops. */
public class WeatherNotifier extends Module {
	private boolean rain;
	private boolean thunder;
	private boolean first = true;

	public WeatherNotifier() {
		super("Weather Notifier", "Chat message when the weather changes.", Category.MISC);
	}

	@Override
	public void onEnable() {
		first = true;
	}

	@Override
	public void onTick() {
		if (mc.level == null) {
			return;
		}
		boolean r = mc.level.isRaining();
		boolean t = mc.level.isThundering();
		if (!first) {
			if (t != thunder) {
				InvUtil.message(t ? "Thunderstorm started." : "Thunderstorm ended.");
			} else if (r != rain) {
				InvUtil.message(r ? "It started raining." : "The rain stopped.");
			}
		}
		rain = r;
		thunder = t;
		first = false;
	}
}
