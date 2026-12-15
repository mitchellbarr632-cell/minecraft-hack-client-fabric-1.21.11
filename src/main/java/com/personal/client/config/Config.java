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

	public static void save() {
		ModuleManager mm = ModuleManager.INSTANCE;
		JsonObject root = new JsonObject();
		root.addProperty("menuKey", mm.menuKey);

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
		} catch (Exception e) {
			PersonalClient.LOGGER.error("Could not load config (using defaults)", e);
		}
	}
}
