package com.personal.client.module.donut;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.Optional;

/**
 * Shows a name of your choosing instead of your username in the tab list, above your head and on
 * any server scoreboard. Only you see the change. Set the name with /myname <text>.
 */
public class NameChanger extends Module {
	public static volatile String customName = "Player";
	private static volatile NameChanger instance;

	public NameChanger() {
		super("Name Changer", "Your name in tab, above your head and on scoreboards. Set it with /myname <text>.", Category.MISC);
		instance = this;
	}

	/** Returns a copy of the component with your real name swapped out, or null if nothing to change. */
	public static MutableComponent rewrite(Component original) {
		NameChanger m = instance;
		if (m == null || !m.isEnabled() || original == null) {
			return null;
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return null;
		}
		String real = mc.getUser().getName();
		if (real == null || real.isEmpty() || !original.getString().contains(real)) {
			return null;
		}
		String replacement = customName.replace('&', '\u00a7');
		MutableComponent out = Component.empty();
		original.visit((Style style, String text) -> {
			out.append(Component.literal(text.replace(real, replacement)).withStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}
}
