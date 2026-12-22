package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.module.render.Freecam;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/**
 * Look around freely without turning your body. The camera sits at your eyes and follows you, mouse
 * movement turns only the camera, and you keep walking and aiming the way your body faces.
 */
public class Freelook extends Module {
	private static volatile boolean active;

	private ArmorStand camera;
	private float lockYaw;
	private float lockPitch;
	private float camYaw;
	private float camPitch;

	public Freelook() {
		super("Freelook", "Look around without turning your body or your aim.", Category.MISC);
	}

	public static boolean isActive() {
		return active;
	}

	@Override
	public void onEnable() {
		if (mc.player == null || mc.level == null || Freecam.isActive()) {
			setEnabled(false);
			return;
		}
		lockYaw = mc.player.getYRot();
		lockPitch = mc.player.getXRot();
		camYaw = lockYaw;
		camPitch = lockPitch;
		camera = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
		camera.setNoGravity(true);
		camera.setInvisible(true);
		place(mc.player.getEyePosition());
		mc.setCameraEntity(camera);
		active = true;
	}

	@Override
	public void onDisable() {
		active = false;
		if (mc.player != null) {
			mc.setCameraEntity(mc.player);
			holdBody();
		}
		camera = null;
	}

	@Override
	public void onTick() {
		if (camera == null || mc.player == null) {
			return;
		}
		Entity current = mc.getCameraEntity();
		if (current != camera || Freecam.isActive()) {
			setEnabled(false);
		}
	}

	@Override
	public void onRender3D(float partialTick) {
		if (camera == null || mc.player == null) {
			return;
		}
		camYaw += mc.player.getYRot() - lockYaw;
		camPitch = Math.max(-90f, Math.min(90f, camPitch + (mc.player.getXRot() - lockPitch)));
		holdBody();
		place(mc.player.getEyePosition(partialTick));
	}

	private void holdBody() {
		LocalPlayer p = mc.player;
		p.setYRot(lockYaw);
		p.setXRot(lockPitch);
		p.yRotO = lockYaw;
		p.xRotO = lockPitch;
		p.yHeadRot = lockYaw;
		p.yHeadRotO = lockYaw;
	}

	private void place(Vec3 eyePos) {
		double y = eyePos.y - camera.getEyeHeight();
		camera.setPos(eyePos.x, y, eyePos.z);
		camera.xo = eyePos.x;
		camera.yo = y;
		camera.zo = eyePos.z;
		camera.xOld = eyePos.x;
		camera.yOld = y;
		camera.zOld = eyePos.z;
		camera.setYRot(camYaw);
		camera.setXRot(camPitch);
		camera.yRotO = camYaw;
		camera.xRotO = camPitch;
		camera.yHeadRot = camYaw;
		camera.yHeadRotO = camYaw;
		camera.yBodyRot = camYaw;
		camera.yBodyRotO = camYaw;
	}
}
