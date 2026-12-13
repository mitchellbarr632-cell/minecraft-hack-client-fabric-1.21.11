package com.personal.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Projects a world position to GUI-scaled screen coordinates using the camera entity's
 * position and rotation, so labels (nametags, waypoints, flagged chunks) can be drawn as 2D text.
 * Assumes first person; ignores FOV changes from sprinting/effects, so it can be slightly off.
 */
public final class ScreenProjector {
	private ScreenProjector() {
	}

	/** Returns {x, y, distance} in GUI-scaled pixels, or null if the point is behind the camera. */
	public static double[] project(Vec3 world, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		Entity camEntity = mc.getCameraEntity();
		if (camEntity == null) {
			return null;
		}
		Vec3 eye = camEntity.getEyePosition(partialTick);
		double yaw = Math.toRadians(camEntity.getViewYRot(partialTick));
		double pitch = Math.toRadians(camEntity.getViewXRot(partialTick));

		double fx = -Math.sin(yaw) * Math.cos(pitch);
		double fy = -Math.sin(pitch);
		double fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw);
		double rz = -Math.sin(yaw);
		// up = right x forward
		double ux = 0 * fz - rz * fy;
		double uy = rz * fx - rx * fz;
		double uz = rx * fy - 0 * fx;

		double dx = world.x - eye.x;
		double dy = world.y - eye.y;
		double dz = world.z - eye.z;

		double depth = dx * fx + dy * fy + dz * fz;
		if (depth < 0.05) {
			return null;
		}
		double right = dx * rx + dz * rz;
		double up = dx * ux + dy * uy + dz * uz;

		double fovY = Math.toRadians(mc.options.fov().get());
		double tanHalf = Math.tan(fovY / 2.0);
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		double aspect = (double) w / (double) h;

		double ndcX = right / (depth * tanHalf * aspect);
		double ndcY = up / (depth * tanHalf);
		double sx = (ndcX * 0.5 + 0.5) * w;
		double sy = (0.5 - ndcY * 0.5) * h;
		return new double[]{sx, sy, Math.sqrt(dx * dx + dy * dy + dz * dz)};
	}
}
