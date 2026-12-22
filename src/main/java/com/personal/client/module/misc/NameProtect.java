package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.ModeSetting;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.chat.Component;

/**
 * Replaces your username with an alias in system / game messages shown in chat (handy when recording).
 * Messages from other players' chat lines are not rewritten.
 */
public class NameProtect extends Module {
	private final ModeSetting alias = add(new ModeSetting("Alias", "Player", "Player", "Steve", "Anon", "Hidden"));

	public NameProtect() {
		super("Name Protect", "Hides your username in game messages.", Category.MISC);
		ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
			if (!isEnabled() || mc.player == null) {
				return message;
			}
			String name = mc.player.getName().getString();
			String text = message.getString();
			if (!text.contains(name)) {
				return message;
			}
			return Component.literal(text.replace(name, alias.get()));
		});
	}
}
