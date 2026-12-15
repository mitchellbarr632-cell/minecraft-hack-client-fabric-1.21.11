package com.personal.client.module;

import com.personal.client.gui.ClickGuiScreen;
import com.personal.client.module.render.BlockHighlight;
import com.personal.client.module.render.ChunkBorders;
import com.personal.client.module.render.EntityEsp;
import com.personal.client.module.render.Freecam;
import com.personal.client.module.render.Fullbright;
import com.personal.client.module.render.LightOverlay;
import com.personal.client.module.render.Nametags;
import com.personal.client.module.render.OreEsp;
import com.personal.client.module.render.StorageEsp;
import com.personal.client.module.render.BlockFinder;
import com.personal.client.module.render.SignFrameEsp;
import com.personal.client.module.render.Trajectories;
import com.personal.client.module.render.XRay;
import com.personal.client.module.automation.*;
import com.personal.client.module.qol.*;
import com.personal.client.module.utility.CoordsHud;
import com.personal.client.module.utility.ModuleList;
import com.personal.client.module.utility.Waypoints;
import com.personal.client.module.world.SusChunkDetector;
import com.personal.client.module.world.SoundDetector;
import com.personal.client.module.world.StaffDetector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManager {
	public static final ModuleManager INSTANCE = new ModuleManager();

	public static final int DEFAULT_MENU_KEY = GLFW.GLFW_KEY_B;

	public final List<Module> modules = new ArrayList<>();
	public int menuKey = DEFAULT_MENU_KEY;

	private final Map<Integer, Boolean> keyState = new HashMap<>();

	private ModuleManager() {
	}

	public void init() {
		// Render
		modules.add(new StorageEsp());
		modules.add(new SignFrameEsp());
		modules.add(new BlockFinder());
		modules.add(new Trajectories());
		modules.add(new XRay());
		modules.add(new Fullbright());
		modules.add(new OreEsp());
		modules.add(new Freecam());
		modules.add(new EntityEsp());
		modules.add(new Nametags());
		modules.add(new BlockHighlight());
		modules.add(new ChunkBorders());
		modules.add(new LightOverlay());
		// World
		modules.add(new SusChunkDetector());
		modules.add(new Waypoints());
		modules.add(new SoundDetector());
		modules.add(new StaffDetector());
		// Automation
		modules.add(new AutoEat());
		modules.add(new AutoTotem());
		modules.add(new AutoArmor());
		modules.add(new AutoFish());
		modules.add(new AutoMine());
		modules.add(new AfkMine());
		modules.add(new AutoBridge());
		// Quality of life
		modules.add(new AntiAfk());
		modules.add(new FastPlace());
		modules.add(new AutoRespawn());
		modules.add(new ItemCounter());
		modules.add(new InventorySorter());
		modules.add(new MoveAll());
		modules.add(new CoordsHud());
		modules.add(new ModuleList());
	}

	@SuppressWarnings("unchecked")
	public <T extends Module> T get(Class<T> type) {
		for (Module m : modules) {
			if (m.getClass() == type) {
				return (T) m;
			}
		}
		throw new IllegalStateException("Module not registered: " + type);
	}

	public List<Module> in(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module m : modules) {
			if (m.category == category) {
				out.add(m);
			}
		}
		return out;
	}

	public Module byName(String name) {
		for (Module m : modules) {
			if (m.name.equalsIgnoreCase(name)) {
				return m;
			}
		}
		return null;
	}

	/** Polls GLFW for the menu key and every module key. Edge-triggered, ignored while a screen is open. */
	public void tick() {
		Minecraft mc = Minecraft.getInstance();
		boolean canUseKeys = mc.screen == null && mc.player != null;

		boolean menuPressed = edge(menuKey);
		// After the menu closes, ignore the menu key until it has been released, otherwise the same
		// key press that closed the menu would open it again on the next tick.
		if (menuLatched) {
			if (!isDown(menuKey)) {
				menuLatched = false;
			}
			menuPressed = false;
		}
		if (menuPressed && canUseKeys) {
			mc.setScreen(new ClickGuiScreen());
		}
		for (Module m : modules) {
			if (m.getKey() != Module.NO_KEY && edge(m.getKey()) && canUseKeys) {
				m.toggle();
			}
		}
		if (mc.player == null || mc.level == null) {
			return;
		}
		for (Module m : modules) {
			if (m.isEnabled()) {
				m.onTick();
			}
		}
	}

	public void renderWorld(float partialTick) {
		for (Module m : modules) {
			if (m.isEnabled()) {
				m.onRender3D(partialTick);
			}
		}
	}

	public void renderHud(GuiGraphics graphics, float partialTick) {
		for (Module m : modules) {
			if (m.isEnabled()) {
				m.onRenderHud(graphics, partialTick);
			}
		}
	}

	private boolean menuLatched;

	/** Called by the menu when it closes. */
	public void latchMenuKey() {
		menuLatched = true;
	}

	private static boolean isDown(int key) {
		long window = GLFW.glfwGetCurrentContext();
		return key >= 0 && window != 0L && GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
	}

	/** Returns true only on the tick a key goes from released to pressed. */
	private boolean edge(int key) {
		if (key < 0) {
			return false;
		}
		long window = GLFW.glfwGetCurrentContext();
		boolean down = window != 0L && GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
		boolean was = keyState.getOrDefault(key, false);
		keyState.put(key, down);
		return down && !was;
	}
}
