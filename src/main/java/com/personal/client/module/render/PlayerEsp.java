package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.GhostPlayer;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.NumberSetting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Boxes other players through walls. */
public class PlayerEsp extends Module {
	private final NumberSetting range = add(new NumberSetting("Range", 128, 16, 256, 8));
	private final BoolSetting filled = add(new BoolSetting("Filled", false));
	private final BoolSetting spectators = add(new BoolSetting("Show Spectators", true));
	private final ColorSetting color = add(new ColorSetting("Color", 0xFF4FA3));

	public PlayerEsp() {
		super("Player ESP", "Boxes other players through walls.", Category.RENDER);
	}

	@Override
	public void onRender3D(float partialTick) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		double r2 = range.get() * range.get();
		for (Player p : mc.level.players()) {
			if (p == mc.player || p instanceof GhostPlayer || p == mc.getCameraEntity() || p.distanceToSqr(mc.player) > r2) {
				continue;
			}
			if (p.isSpectator() && !spectators.get()) {
				continue;
			}
			Vec3 at = p.getPosition(partialTick);
			AABB box = p.getBoundingBox().move(at.x - p.getX(), at.y - p.getY(), at.z - p.getZ());
			int col = p.isSpectator() ? 0x55FFFF : color.get();
			if (filled.get()) {
				RenderUtil.filledBox(box, col, 60);
			}
			RenderUtil.outlineBox(box, col, 255);
		}
	}
}
