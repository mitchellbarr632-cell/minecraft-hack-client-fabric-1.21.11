package com.personal.client.module.client;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.NumberSetting;

import java.util.ArrayList;
import java.util.List;

/** A ring spreads out under your feet each time you jump. */
public class JumpCircles extends Module {
	private final NumberSetting maxRadius = add(new NumberSetting("Radius", 2.5, 1, 6, 0.5));
	private final NumberSetting life = add(new NumberSetting("Lifetime (ticks)", 20, 8, 60, 2));
	private final ColorSetting color = add(new ColorSetting("Color", 0xFF4FA3));

	private record Ring(double x, double y, double z, long born) {
	}

	private final List<Ring> rings = new ArrayList<>();
	private boolean wasOnGround = true;
	private long tick;

	public JumpCircles() {
		super("Jump Circles", "Expanding ring where you jump.", Category.CLIENT);
	}

	@Override
	public void onDisable() {
		rings.clear();
	}

	@Override
	public void onTick() {
		if (mc.player == null) {
			return;
		}
		tick++;
		boolean ground = mc.player.onGround();
		if (wasOnGround && !ground && mc.player.getDeltaMovement().y > 0.2) {
			rings.add(new Ring(mc.player.getX(), mc.player.getY() + 0.02, mc.player.getZ(), tick));
		}
		wasOnGround = ground;
		rings.removeIf(r -> tick - r.born > life.intValue());
	}

	@Override
	public void onRender3D(float partialTick) {
		for (Ring r : rings) {
			double age = (tick - r.born + partialTick) / life.get();
			double radius = age * maxRadius.get();
			int alpha = (int) (220 * (1.0 - age));
			if (alpha <= 4) {
				continue;
			}
			for (int i = 0; i < 40; i++) {
				double a = i * Math.PI * 2 / 40;
				double px = r.x + Math.cos(a) * radius;
				double pz = r.z + Math.sin(a) * radius;
				RenderUtil.flatQuad(px - 0.06, r.y, pz - 0.06, px + 0.06, pz + 0.06, color.get(), alpha);
			}
		}
	}
}
