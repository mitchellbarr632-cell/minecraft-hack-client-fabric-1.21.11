package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.NumberSetting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Detached camera with the real player locked in place.
 *
 *  - Camera: a throw-away armor stand (never added to the world) is the camera entity. It is moved
 *    once per tick (prevEye -> eye) and placed every frame at the interpolated spot, so it is smooth.
 *  - Mouse look: the game turns the real player when you move the mouse. Every frame the turn is
 *    measured, added to the FREECAM's rotation, and the real player is put straight back to the
 *    rotation it had when Freecam was switched on. So the body never turns, and when Freecam ends
 *    you are still facing the same way.
 *  - Clicks: GameRendererMixin makes the game's targeting use the real player (not the camera) while
 *    Freecam is active, so left/right clicks hit what the body is facing, from the body's position.
 *  - WASD / Space / Shift fly the camera relative to where the camera is looking. The movement keys are
 *    released every tick so the body does not walk away.
 */
public class Freecam extends Module {
	private final NumberSetting speed = add(new NumberSetting("Speed", 2.0, 0.2, 8.0, 0.1));

	private static volatile boolean active;

	private ArmorStand camera;
	private Vec3 prevEye = Vec3.ZERO;
	private Vec3 eye = Vec3.ZERO;

	/** Rotation the real player had when Freecam was enabled; it is held here until Freecam ends. */
	private float lockYaw;
	private float lockPitch;
	/** Where the freecam is looking. */
	private float camYaw;
	private float camPitch;

	public Freecam() {
		super("Freecam", "Fly a detached camera. Your body stays put and keeps facing the same way.", Category.VISUAL);
		// Runs before the game reads input for the tick, so held keys are cleared in time.
		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			if (active) {
				releaseMovementKeys();
			}
		});
	}

	/** True while Freecam is on. Read by GameRendererMixin. */
	public static boolean isActive() {
		return active;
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
		lockYaw = mc.player.getYRot();
		lockPitch = mc.player.getXRot();
		camYaw = lockYaw;
		camPitch = lockPitch;

		camera = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
		camera.setNoGravity(true);
		camera.setInvisible(true);
		eye = mc.player.getEyePosition();
		prevEye = eye;
		place(eye);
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
		// Safety: if something else swapped the camera entity away, leave freecam.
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

			double yaw = Math.toRadians(camYaw);
			double pitch = Math.toRadians(camPitch);
			Vec3 look = new Vec3(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
			Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));

			Vec3 move = look.scale(fwd).add(right.scale(side)).add(0, up, 0);
			if (move.lengthSqr() > 0) {
				// 1.0 blocks per tick at speed 1 (twice the previous version).
				eye = eye.add(move.normalize().scale(speed.get()));
			}
		}
	}

	/**
	 * Every frame: take whatever mouse turn the game just applied to the real player, give it to the
	 * camera instead, and put the real player back where it was. The camera is then placed at the
	 * interpolated position. This runs after the frame's camera was set up, so the view lags by one
	 * frame, which is not noticeable.
	 */
	@Override
	public void onRender3D(float partialTick) {
		if (camera == null || mc.player == null) {
			return;
		}
		float dYaw = mc.player.getYRot() - lockYaw;
		float dPitch = mc.player.getXRot() - lockPitch;
		camYaw += dYaw;
		camPitch = Math.max(-90f, Math.min(90f, camPitch + dPitch));
		holdBody();
		place(prevEye.lerp(eye, partialTick));
	}

	/** Puts the real player back to the locked rotation, including the "previous" values used for smoothing. */
	private void holdBody() {
		LocalPlayer p = mc.player;
		p.setYRot(lockYaw);
		p.setXRot(lockPitch);
		p.yRotO = lockYaw;
		p.xRotO = lockPitch;
		p.yHeadRot = lockYaw;
		p.yHeadRotO = lockYaw;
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
	 * Sets the camera's position and rotation, and the matching "previous" values so the game's own
	 * interpolation has nothing to smooth. LivingEntity cameras read the HEAD rotation, so that is set too.
	 */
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
