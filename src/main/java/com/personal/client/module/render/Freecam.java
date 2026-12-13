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
 * Detached camera. A throw-away armor stand (never added to the world) becomes the camera entity.
 *
 * Movement is simulated once per tick (prevEye -> eye) and the camera is placed every frame at the
 * interpolated spot, so it is smooth at any frame rate. Looking uses the player's own rotation, so
 * the mouse works as normal; the real body stays put because the movement keys are released every
 * tick while this module is on. WASD / Space / Shift move relative to where you are looking.
 */
public class Freecam extends Module {
	private final NumberSetting speed = add(new NumberSetting("Speed", 2.0, 0.2, 8.0, 0.1));

	private ArmorStand camera;
	private Vec3 prevEye = Vec3.ZERO;
	private Vec3 eye = Vec3.ZERO;

	public Freecam() {
		super("Freecam", "Fly a detached camera. Your body stays put.", Category.RENDER);
		// Runs before the game reads input for the tick, so held keys are cleared in time.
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
		eye = mc.player.getEyePosition();
		prevEye = eye;
		place(eye, mc.player.getYRot(), mc.player.getXRot());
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

	/** Once per tick: move the camera's target position. */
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

		prevEye = eye;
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
				eye = eye.add(move.normalize().scale(speed.get() * 0.5));
			}
		}
	}

	/**
	 * Every frame: put the camera at the interpolated position and the player's current look.
	 * This runs after the frame's camera was set up, so the view lags by one frame, which is not noticeable.
	 */
	@Override
	public void onRender3D(float partialTick) {
		if (camera == null || mc.player == null) {
			return;
		}
		Vec3 p = prevEye.lerp(eye, partialTick);
		place(p, mc.player.getViewYRot(partialTick), mc.player.getViewXRot(partialTick));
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

	/**
	 * Sets position and rotation, and the matching "previous" values so the game's own
	 * interpolation has nothing to smooth. LivingEntity cameras read the HEAD rotation,
	 * so that is set as well.
	 */
	private void place(Vec3 eyePos, float yaw, float pitch) {
		double y = eyePos.y - camera.getEyeHeight();
		camera.setPos(eyePos.x, y, eyePos.z);
		camera.xo = eyePos.x;
		camera.yo = y;
		camera.zo = eyePos.z;
		camera.xOld = eyePos.x;
		camera.yOld = y;
		camera.zOld = eyePos.z;
		camera.setYRot(yaw);
		camera.setXRot(pitch);
		camera.yRotO = yaw;
		camera.xRotO = pitch;
		camera.yHeadRot = yaw;
		camera.yHeadRotO = yaw;
		camera.yBodyRot = yaw;
		camera.yBodyRotO = yaw;
	}
}
