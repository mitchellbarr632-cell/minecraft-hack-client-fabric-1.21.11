package com.personal.client.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * All through-the-walls drawing goes through here. Every module adds boxes during a frame and
 * the whole lot is flushed in one draw call. If a future Minecraft update changes the render API,
 * this is the only file that needs fixing.
 */
public final class RenderUtil {
	private static final RenderPipeline PIPELINE = RenderPipelines.register(
		RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("personalclient", "pipeline/esp_filled"))
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withBlend(BlendFunction.TRANSLUCENT)
			.withCull(false)
			.build()
	);

	private static final RenderType LAYER = RenderType.create(
		"personalclient_esp",
		RenderSetup.builder(PIPELINE).bufferSize(1536).createRenderSetup()
	);

	private static ByteBufferBuilder allocator;
	private static BufferBuilder buffer;
	private static Matrix4f pose;
	private static Vec3 cam = Vec3.ZERO;
	private static boolean active;

	private RenderUtil() {
	}

	/** Forces the class (and so the pipeline) to load during mod init. */
	public static void init() {
	}

	public static void begin(Matrix4f matrix, Vec3 camera) {
		end();
		pose = new Matrix4f(matrix);
		cam = camera;
		active = true;
	}

	/** The buffer is only created when the first box of a frame is added, so frames with no ESP cost nothing. */
	private static void ensureBuffer() {
		if (buffer == null) {
			allocator = new ByteBufferBuilder(1 << 16);
			buffer = new BufferBuilder(allocator, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
		}
	}

	public static void end() {
		if (!active) {
			return;
		}
		active = false;
		if (buffer == null) {
			return;
		}
		try {
			MeshData mesh = buffer.build();
			if (mesh != null) {
				LAYER.draw(mesh);
			}
		} finally {
			allocator.close();
			buffer = null;
			allocator = null;
		}
	}

	public static boolean isActive() {
		return active;
	}

	public static Vec3 camera() {
		return cam;
	}

	/** Solid translucent box. Colour is 0xRRGGBB. */
	public static void filledBox(AABB b, int rgb, int alpha) {
		if (!active) {
			return;
		}
		box(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha);
	}

	/** Box outline, drawn as 12 thin boxes so no line pipeline is needed. */
	public static void outlineBox(AABB b, int rgb, int alpha) {
		if (!active) {
			return;
		}
		double cx = (b.minX + b.maxX) / 2 - cam.x;
		double cy = (b.minY + b.maxY) / 2 - cam.y;
		double cz = (b.minZ + b.maxZ) / 2 - cam.z;
		double dist = Math.sqrt(cx * cx + cy * cy + cz * cz);
		double t = 0.012 + dist * 0.0011;
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, bl = rgb & 255;
		double x0 = b.minX, y0 = b.minY, z0 = b.minZ, x1 = b.maxX, y1 = b.maxY, z1 = b.maxZ;

		// four edges along X, Y and Z each (written out so nothing is allocated per box)
		box(x0 - t, y0 - t, z0 - t, x1 + t, y0 + t, z0 + t, r, g, bl, alpha);
		box(x0 - t, y0 - t, z1 - t, x1 + t, y0 + t, z1 + t, r, g, bl, alpha);
		box(x0 - t, y1 - t, z0 - t, x1 + t, y1 + t, z0 + t, r, g, bl, alpha);
		box(x0 - t, y1 - t, z1 - t, x1 + t, y1 + t, z1 + t, r, g, bl, alpha);
		box(x0 - t, y0 - t, z0 - t, x0 + t, y1 + t, z0 + t, r, g, bl, alpha);
		box(x0 - t, y0 - t, z1 - t, x0 + t, y1 + t, z1 + t, r, g, bl, alpha);
		box(x1 - t, y0 - t, z0 - t, x1 + t, y1 + t, z0 + t, r, g, bl, alpha);
		box(x1 - t, y0 - t, z1 - t, x1 + t, y1 + t, z1 + t, r, g, bl, alpha);
		box(x0 - t, y0 - t, z0 - t, x0 + t, y0 + t, z1 + t, r, g, bl, alpha);
		box(x0 - t, y1 - t, z0 - t, x0 + t, y1 + t, z1 + t, r, g, bl, alpha);
		box(x1 - t, y0 - t, z0 - t, x1 + t, y0 + t, z1 + t, r, g, bl, alpha);
		box(x1 - t, y1 - t, z0 - t, x1 + t, y1 + t, z1 + t, r, g, bl, alpha);
	}

	/** A thin vertical line, used for chunk borders. */
	public static void verticalLine(double x, double y0, double y1, double z, double thickness, int rgb, int alpha) {
		if (!active) {
			return;
		}
		box(x - thickness, y0, z - thickness, x + thickness, y1, z + thickness,
			(rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha);
	}

	/** A flat horizontal strip, used for chunk borders and light overlay. */
	public static void flatQuad(double x0, double y, double z0, double x1, double z1, int rgb, int alpha) {
		if (!active) {
			return;
		}
		box(x0, y, z0, x1, y + 0.01, z1, (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha);
	}

	private static void box(double x0, double y0, double z0, double x1, double y1, double z1, int r, int g, int b, int a) {
		ensureBuffer();
		float ax = (float) (x0 - cam.x), ay = (float) (y0 - cam.y), az = (float) (z0 - cam.z);
		float bx = (float) (x1 - cam.x), by = (float) (y1 - cam.y), bz = (float) (z1 - cam.z);

		// -Y / +Y
		quad(ax, ay, az, bx, ay, az, bx, ay, bz, ax, ay, bz, r, g, b, a);
		quad(ax, by, az, ax, by, bz, bx, by, bz, bx, by, az, r, g, b, a);
		// -Z / +Z
		quad(ax, ay, az, ax, by, az, bx, by, az, bx, ay, az, r, g, b, a);
		quad(ax, ay, bz, bx, ay, bz, bx, by, bz, ax, by, bz, r, g, b, a);
		// -X / +X
		quad(ax, ay, az, ax, ay, bz, ax, by, bz, ax, by, az, r, g, b, a);
		quad(bx, ay, az, bx, by, az, bx, by, bz, bx, ay, bz, r, g, b, a);
	}

	private static void quad(float x1, float y1, float z1, float x2, float y2, float z2,
							 float x3, float y3, float z3, float x4, float y4, float z4,
							 int r, int g, int b, int a) {
		buffer.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
		buffer.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
		buffer.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);
		buffer.addVertex(pose, x4, y4, z4).setColor(r, g, b, a);
	}
}
