package com.personal.client.module.render;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.mojang.authlib.GameProfile;
import com.personal.client.render.GhostPlayer;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import java.util.UUID;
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
	private final NumberSetting speed = add(new NumberSetting("Speed", 2.0, 0.2, 10.0, 0.1));

	private final NumberSetting smooth = add(new NumberSetting("Smoothing", 0.5, 0.0, 0.9, 0.05));
	private final BoolSetting keepActions = add(new BoolSetting("Keep Moving / Mining", true));
	private final BoolSetting showBody = add(new BoolSetting("Show My Body", true));

	private static volatile boolean active;

	/** Keys that were held when Freecam was switched on; they stay held for the real player. */
	private boolean fUp, fDown, fLeft, fRight, fJump, fShift, fSprint, fAttack, fUse;
	private Vec3 velocity = Vec3.ZERO;
	private GhostPlayer ghost;
	private UUID realUuid;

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
		super("Freecam", "Fly a detached camera. Your body stays put and keeps facing the same way.", Category.MISC);
		// Runs before the game reads input for the tick, so held keys are cleared in time.
		ClientTickEvents.START_CLIENT_TICK.register(client -> {
			if (active) {
				releaseMovementKeys();
			}
		});
	}

	private long speedMsgUntil;

	/** Mouse wheel while Freecam is on: faster / slower. Called by MouseHandlerMixin. */
	public void adjustSpeed(double notches) {
		double step = Math.max(0.2, speed.get() * 0.12);
		speed.set(speed.get() + notches * step);
		speedMsgUntil = System.currentTimeMillis() + 1500;
	}

	@Override
	public void onRenderHud(net.minecraft.client.gui.GuiGraphics g, float partialTick) {
		if (System.currentTimeMillis() > speedMsgUntil) {
			return;
		}
		String s = String.format("Freecam speed  %.1f", speed.get());
		int w = mc.font.width(s);
		int x = g.guiWidth() / 2 - w / 2;
		int y = g.guiHeight() - 56;
		g.fill(x - 5, y - 3, x + w + 5, y + 11, 0xAA000000);
		g.drawString(mc.font, s, x, y, 0xFFE8EAF0, false);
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
		if (mc.player == null || mc.level == null || com.personal.client.module.misc.Freelook.isActive()) {
			setEnabled(false);
			return;
		}
		lockYaw = mc.player.getYRot();
		lockPitch = mc.player.getXRot();
		camYaw = lockYaw;
		camPitch = lockPitch;
		velocity = Vec3.ZERO;
		var o = mc.options;
		fUp = o.keyUp.isDown();
		fDown = o.keyDown.isDown();
		fLeft = o.keyLeft.isDown();
		fRight = o.keyRight.isDown();
		fJump = o.keyJump.isDown();
		fShift = o.keyShift.isDown();
		fSprint = o.keySprint.isDown();
		fAttack = o.keyAttack.isDown();
		fUse = o.keyUse.isDown();

		camera = new ArmorStand(mc.level, mc.player.getX(), mc.player.getY(), mc.player.getZ());
		camera.setNoGravity(true);
		camera.setInvisible(true);
		eye = mc.player.getEyePosition();
		prevEye = eye;
		place(eye);
		mc.setCameraEntity(camera);
		active = true;
		if (showBody.get()) {
			spawnGhost();
		}
	}

	private void spawnGhost() {
		try {
			GameProfile profile = mc.player.getGameProfile();
			realUuid = mc.player.getUUID();
			ghost = new GhostPlayer(mc.level, profile);
			// Unique id and uuid while it is added, so it cannot clash with the real player or the server's entities.
			ghost.setId(2_000_000_000 + (int) (Math.random() * 1_000_000));
			ghost.setUUID(UUID.randomUUID());
			ghost.setNoGravity(true);
			mc.level.addEntity(ghost);
			// Back to the real uuid so the game finds your skin for it.
			ghost.setUUID(realUuid);
			syncGhost(1.0f);
		} catch (Throwable t) {
			System.err.println("[Sus Client] Could not show body in Freecam: " + t);
			ghost = null;
		}
	}

	private void removeGhost() {
		if (ghost != null) {
			try {
				ghost.setUUID(UUID.randomUUID());
				ghost.discard();
			} catch (Throwable t) {
				System.err.println("[Sus Client] Could not remove Freecam body: " + t);
			}
			ghost = null;
		}
	}

	/** Copies the real player's position, pose, held items and arm swing onto the body copy. */
	private void syncGhost(float partialTick) {
		if (ghost == null || mc.player == null) {
			return;
		}
		LocalPlayer p = mc.player;
		Vec3 pos = p.getPosition(partialTick);
		ghost.setPos(pos.x, pos.y, pos.z);
		ghost.setYRot(lockYaw);
		ghost.setXRot(lockPitch);
		ghost.yRotO = lockYaw;
		ghost.xRotO = lockPitch;
		ghost.yHeadRot = lockYaw;
		ghost.yHeadRotO = lockYaw;
		ghost.yBodyRot = p.yBodyRot;
		ghost.yBodyRotO = p.yBodyRotO;
		ghost.setPose(p.getPose());
		ghost.setSprinting(p.isSprinting());
		ghost.setShiftKeyDown(p.isShiftKeyDown());
		ghost.setOnGround(p.onGround());
		ghost.swinging = p.swinging;
		ghost.swingTime = p.swingTime;
		ghost.attackAnim = p.attackAnim;
		ghost.oAttackAnim = p.oAttackAnim;
	}

	private void copyEquipment() {
		if (ghost == null || mc.player == null) {
			return;
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			ghost.setItemSlot(slot, mc.player.getItemBySlot(slot).copy());
		}
		// Lets the copy's legs swing while you walk.
		ghost.setDeltaMovement(mc.player.getDeltaMovement());
	}

	@Override
	public void onDisable() {
		active = false;
		removeGhost();
		if (mc.player != null) {
			mc.setCameraEntity(mc.player);
			holdBody();
		}
		// Hand the keys back to what is physically held right now.
		try {
			KeyMapping.setAll();
		} catch (Throwable t) {
			// ignored
		}
		camera = null;
	}

	/**
	 * The real player gets the keys that were held when Freecam started (or nothing, if Keep Moving is
	 * off), so it carries on walking, mining or using an item while the camera is flown with WASD.
	 */
	private void releaseMovementKeys() {
		boolean k = keepActions.get();
		mc.options.keyUp.setDown(k && fUp);
		mc.options.keyDown.setDown(k && fDown);
		mc.options.keyLeft.setDown(k && fLeft);
		mc.options.keyRight.setDown(k && fRight);
		mc.options.keyJump.setDown(k && fJump);
		mc.options.keyShift.setDown(k && fShift);
		mc.options.keySprint.setDown(k && fSprint);
		if (k && fAttack) {
			mc.options.keyAttack.setDown(true);
		}
		if (k && fUse) {
			mc.options.keyUse.setDown(true);
		}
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
			Vec3 target = move.lengthSqr() > 0 ? move.normalize().scale(speed.get()) : Vec3.ZERO;
			// Ease towards the wanted speed so starting and stopping feel smooth.
			velocity = velocity.add(target.subtract(velocity).scale(1.0 - smooth.get()));
		} else {
			velocity = velocity.scale(0.5);
		}
		if (velocity.lengthSqr() < 1.0E-6) {
			velocity = Vec3.ZERO;
		}
		eye = eye.add(velocity);
		copyEquipment();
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
		syncGhost(partialTick);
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
