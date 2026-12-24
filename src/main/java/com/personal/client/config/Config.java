package com.personal.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.personal.client.PersonalClient;
import com.personal.client.module.Module;
import com.personal.client.module.ModuleManager;
import com.personal.client.module.utility.Waypoints;
import com.personal.client.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saves and loads toggles, keybinds, settings and waypoints to config/personalclient.json. */
public final class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("personalclient.json");

	private Config() {
	}

	/** The whole config as text (for Config Share). */
	public static String exportString() {
		return GSON.toJson(buildRoot());
	}

	/** Applies config text copied from exportString(). Returns false if it is not valid. */
	public static boolean importString(String text) {
		try {
			JsonObject root = GSON.fromJson(text, JsonObject.class);
			if (root == null || !root.has("modules")) {
				return false;
			}
			apply(root);
			save();
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	private static JsonObject buildRoot() {
		ModuleManager mm = ModuleManager.INSTANCE;
		JsonObject root = new JsonObject();
		root.addProperty("menuKey", mm.menuKey);
		root.addProperty("themeMode", com.personal.client.gui.Theme.mode);
		root.addProperty("themeCustom", com.personal.client.gui.Theme.custom);
		root.addProperty("volume", com.personal.client.gui.Theme.volume);
		root.addProperty("soundOpen", com.personal.client.gui.Theme.soundOpen);
		root.addProperty("soundHover", com.personal.client.gui.Theme.soundHover);
		root.addProperty("soundClick", com.personal.client.gui.Theme.soundClick);
		root.addProperty("soundNotify", com.personal.client.gui.Theme.soundNotify);
		root.addProperty("layout", com.personal.client.gui.Theme.layout);
		JsonArray favs = new JsonArray();
		for (String f : com.personal.client.gui.Theme.favourites) {
			favs.add(f);
		}
		root.add("favourites", favs);
		root.addProperty("customName", com.personal.client.module.donut.NameChanger.customName);

		JsonObject mods = new JsonObject();
		for (Module m : mm.modules) {
			JsonObject o = new JsonObject();
			o.addProperty("enabled", m.isEnabled());
			o.addProperty("key", m.getKey());
			JsonObject s = new JsonObject();
			for (Setting<?> setting : m.settings) {
				s.add(setting.name, setting.save());
			}
			o.add("settings", s);
			mods.add(m.name, o);
		}
		root.add("modules", mods);

		Waypoints wp = mm.get(Waypoints.class);
		root.add("waypoints", wp.save());
		return root;
	}

	public static void save() {
		JsonObject root = buildRoot();
		try (Writer w = Files.newBufferedWriter(FILE)) {
			GSON.toJson(root, w);
		} catch (IOException e) {
			PersonalClient.LOGGER.error("Could not save config", e);
		}
	}

	public static void load() {
		if (!Files.exists(FILE)) {
			return;
		}
		ModuleManager mm = ModuleManager.INSTANCE;
		try (Reader r = Files.newBufferedReader(FILE)) {
			JsonObject root = GSON.fromJson(r, JsonObject.class);
			if (root == null) {
				return;
			}
			apply(root);
		} catch (Exception e) {
			PersonalClient.LOGGER.error("Could not load config (using defaults)", e);
		}
	}

	private static void apply(JsonObject root) {
		ModuleManager mm = ModuleManager.INSTANCE;
		{
			if (root.has("themeMode")) {
				com.personal.client.gui.Theme.mode = root.get("themeMode").getAsInt();
			}
			if (root.has("themeCustom")) {
				com.personal.client.gui.Theme.custom = root.get("themeCustom").getAsInt() & 0xFFFFFF;
			}
			if (root.has("volume")) {
				com.personal.client.gui.Theme.volume = root.get("volume").getAsDouble();
			}
			if (root.has("soundOpen")) {
				com.personal.client.gui.Theme.soundOpen = root.get("soundOpen").getAsBoolean();
			}
			if (root.has("soundHover")) {
				com.personal.client.gui.Theme.soundHover = root.get("soundHover").getAsBoolean();
			}
			if (root.has("soundClick")) {
				com.personal.client.gui.Theme.soundClick = root.get("soundClick").getAsBoolean();
			}
			if (root.has("layout")) {
				com.personal.client.gui.Theme.layout = Math.max(0, Math.min(2, root.get("layout").getAsInt()));
			}
			if (root.has("favourites")) {
				com.personal.client.gui.Theme.favourites.clear();
				for (JsonElement e : root.getAsJsonArray("favourites")) {
					com.personal.client.gui.Theme.favourites.add(e.getAsString());
				}
			}
			if (root.has("customName")) {
				com.personal.client.module.donut.NameChanger.customName = root.get("customName").getAsString();
			}
			if (root.has("soundNotify")) {
				com.personal.client.gui.Theme.soundNotify = root.get("soundNotify").getAsBoolean();
			}
			if (root.has("menuKey")) {
				int saved = root.get("menuKey").getAsInt(); if (saved != org.lwjgl.glfw.GLFW.GLFW_KEY_P) { mm.menuKey = saved; }
			}
			JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
			for (Module m : mm.modules) {
				if (!mods.has(m.name)) {
					continue;
				}
				JsonObject o = mods.getAsJsonObject(m.name);
				if (o.has("key")) {
					m.setKey(o.get("key").getAsInt());
				}
				if (o.has("settings")) {
					JsonObject s = o.getAsJsonObject("settings");
					for (Setting<?> setting : m.settings) {
						JsonElement e = s.get(setting.name);
						if (e != null) {
							setting.load(e);
						}
					}
				}
				if (o.has("enabled")) {
					m.setEnabled(o.get("enabled").getAsBoolean());
				}
			}
			if (root.has("waypoints")) {
				JsonArray arr = root.getAsJsonArray("waypoints");
				mm.get(Waypoints.class).load(arr);
			}
		}
	}
}
