package com.personal.client.module.combat;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.GhostPlayer;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** Makes other players easier to aim at by growing the area the crosshair counts as a hit. */
public class Hitbox extends Module {
	private static volatile boolean on;
	private static volatile float expand;
	private static volatile boolean playersOnly;

	private final NumberSetting size = addPinned(new NumberSetting("Expand", 0.3, 0.0, 1.0, 0.05));
	private final BoolSetting players = add(new BoolSetting("Players Only", true));

	public Hitbox() {
		super("Hitbox", "Makes other players easier to hit.", Category.COMBAT);
	}

	@Override
	public void onEnable() {
		on = true;
	}

	@Override
	public void onDisable() {
		on = false;
	}

	@Override
	public void onTick() {
		expand = size.floatValue();
		playersOnly = players.get();
	}

	/** Called from EntityMixin. */
	public static float extraFor(Entity e) {
		if (!on || e == Minecraft.getInstance().player || e instanceof GhostPlayer) {
			return 0f;
		}
		if (playersOnly && !(e instanceof Player)) {
			return 0f;
		}
		return expand;
	}
}
