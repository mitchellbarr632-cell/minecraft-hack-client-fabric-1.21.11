package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Detached camera. A throw-away armor stand (never added to the world) becomes the camera entity,
 * and is moved with WASD / Space / Shift. The real player is held still by releasing the
 * movement keys every tick while this module is on.
 */
public class Freecam extends Module {
	private final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.1, 5.0, 0.1));

	private ArmorStand camera;
	private Vec3 pos = Vec3.ZERO;
	private Vec3 prev = Vec3.ZERO;

	public Freecam() {
		super("Freecam", "Fly a detached camera. Your body stays put.", Category.RENDER);
		// Runs before the game processes input for the tick, so held keys are cleared in time.
		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			if (isEnabled() && camera != null) {
				releaseMovementKeys();
			}
		});
	}

	@Override
	public String getHudInfo() {
		return String.format("%.1f", speed.get());
	}

	@Override
	public void onEnable() {
		if (mc.player == null || mc.level == null) {
			setEnabled(false);
			return;
		}
		camera = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
		camera.setNoGravity(true);
		camera.setInvisible(true);
		pos = mc.player.getEyePosition();
		prev = pos;
		syncCamera();
		mc.setCameraEntity(camera);
	}

	@Override
	public void onDisable() {
		if (mc.player != null) {
			mc.setCameraEntity(mc.player);
		}
		camera = null;
	}

	private void releaseMovementKeys() {
		unpress(mc.options.keyUp);
		unpress(mc.options.keyDown);
		unpress(mc.options.keyLeft);
		unpress(mc.options.keyRight);
		unpress(mc.options.keyJump);
		unpress(mc.options.keyShift);
		unpress(mc.options.keySprint);
	}

	private static void unpress(KeyMapping key) {
		key.setDown(false);
	}

	@Override
	public void onTick() {
		if (camera == null || mc.player == null) {
			return;
		}
		// Safety: if something else swapped the camera entity back, leave freecam.
		Entity current = mc.getCameraEntity();
		if (current != camera) {
			setEnabled(false);
			return;
		}

		prev = pos;
		if (mc.screen == null) {
			long w = GLFW.glfwGetCurrentContext();
			double fwd = axis(w, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_S);
			double side = axis(w, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_A);
			double up = axis(w, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_LEFT_SHIFT);

			double yaw = Math.toRadians(mc.player.getYRot());
			double pitch = Math.toRadians(mc.player.getXRot());
			Vec3 look = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
			Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));

			Vec3 move = look.scale(fwd).add(right.scale(-side)).add(0, up, 0);
			if (move.lengthSqr() > 0) {
				pos = pos.add(move.normalize().scale(speed.get() * 0.5));
			}
		}
		syncCamera();
	}

	private static double axis(long window, int plus, int minus) {
		double v = 0;
		if (window != 0L && GLFW.glfwGetKey(window, plus) == GLFW.GLFW_PRESS) {
			v += 1;
		}
		if (window != 0L && GLFW.glfwGetKey(window, minus) == GLFW.GLFW_PRESS) {
			v -= 1;
		}
		return v;
	}

	/** Copies position and rotation into the camera entity, including the "previous" values used for smoothing. */
	private void syncCamera() {
		double eye = camera.getEyeHeight();
		camera.setPos(pos.x, pos.y - eye, pos.z);
		camera.xo = prev.x;
		camera.yo = prev.y - eye;
		camera.zo = prev.z;
		camera.xOld = prev.x;
		camera.yOld = prev.y - eye;
		camera.zOld = prev.z;
		camera.setYRot(mc.player.getYRot());
		camera.setXRot(mc.player.getXRot());
		camera.yRotO = mc.player.yRotO;
		camera.xRotO = mc.player.xRotO;
	}
}
