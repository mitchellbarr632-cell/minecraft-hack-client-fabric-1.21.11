package com.personal.client.module.utility;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.render.RenderUtil;
import com.personal.client.render.ScreenProjector;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.util.Dim;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Saved locations, shown as a beam plus a distance label. Managed with /waypoint. */
public class Waypoints extends Module {
	public record Waypoint(String name, int x, int y, int z, String dimension, int color) {
	}

	private final NumberSetting maxDistance = add(new NumberSetting("Max Distance", 2000, 100, 10000, 100));
	private final BoolSetting beams = add(new BoolSetting("Beams", true));

	private final List<Waypoint> list = new ArrayList<>();

	public Waypoints() {
		super("Waypoints", "Saved locations. Use /waypoint add|remove|list.", Category.UTILITY);
	}

	public List<Waypoint> all() {
		return list;
	}

	public boolean add(String name, BlockPos pos, int color) {
		if (mc.level == null || find(name) != null) {
			return false;
		}
		list.add(new Waypoint(name, pos.getX(), pos.getY(), pos.getZ(), Dim.id(mc.level), color));
		return true;
	}

	public boolean remove(String name) {
		Waypoint w = find(name);
		return w != null && list.remove(w);
	}

	public Waypoint find(String name) {
		for (Waypoint w : list) {
			if (w.name().equalsIgnoreCase(name)) {
				return w;
			}
		}
		return null;
	}

	@Override
	public void onRender3D(float partialTick) {
		if (!beams.get() || mc.level == null || mc.player == null) {
			return;
		}
		String dim = Dim.id(mc.level);
		for (Waypoint w : list) {
			if (!w.dimension().equals(dim) || tooFar(w)) {
				continue;
			}
			RenderUtil.filledBox(new AABB(w.x() + 0.35, w.y(), w.z() + 0.35, w.x() + 0.65, w.y() + 1.0, w.z() + 0.65), w.color(), 200);
			RenderUtil.verticalLine(w.x() + 0.5, w.y() + 1.0, w.y() + 256, w.z() + 0.5, 0.04, w.color(), 90);
		}
	}

	@Override
	public void onRenderHud(GuiGraphics g, float partialTick) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		String dim = Dim.id(mc.level);
		for (Waypoint w : list) {
			if (!w.dimension().equals(dim) || tooFar(w)) {
				continue;
			}
			double[] s = ScreenProjector.project(new Vec3(w.x() + 0.5, w.y() + 1.6, w.z() + 0.5), partialTick);
			if (s == null) {
				continue;
			}
			String text = w.name() + "  " + Math.round(s[2]) + "m";
			int tw = mc.font.width(text);
			int x = (int) s[0] - tw / 2;
			int y = (int) s[1] - 4;
			g.fill(x - 3, y - 2, x + tw + 3, y + 10, 0x99000000);
			g.drawString(mc.font, text, x, y, 0xFF000000 | w.color(), false);
		}
	}

	private boolean tooFar(Waypoint w) {
		double dx = w.x() + 0.5 - mc.player.getX();
		double dz = w.z() + 0.5 - mc.player.getZ();
		double max = maxDistance.get();
		return dx * dx + dz * dz > max * max;
	}

	public JsonArray save() {
		JsonArray arr = new JsonArray();
		for (Waypoint w : list) {
			JsonObject o = new JsonObject();
			o.addProperty("name", w.name());
			o.addProperty("x", w.x());
			o.addProperty("y", w.y());
			o.addProperty("z", w.z());
			o.addProperty("dimension", w.dimension());
			o.addProperty("color", w.color());
			arr.add(o);
		}
		return arr;
	}

	public void load(JsonArray arr) {
		list.clear();
		for (JsonElement e : arr) {
			if (!e.isJsonObject()) {
				continue;
			}
			JsonObject o = e.getAsJsonObject();
			list.add(new Waypoint(
				o.get("name").getAsString(),
				o.get("x").getAsInt(),
				o.get("y").getAsInt(),
				o.get("z").getAsInt(),
				o.get("dimension").getAsString(),
				o.has("color") ? o.get("color").getAsInt() : 0x6C8CFF));
		}
	}
}
