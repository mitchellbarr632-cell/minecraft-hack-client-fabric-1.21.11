package com.personal.client.module;

import com.personal.client.gui.ClickGuiScreen;
import com.personal.client.module.automation.*;
import com.personal.client.module.client.*;
import com.personal.client.module.combat.*;
import com.personal.client.module.misc.*;
import com.personal.client.module.qol.*;
import com.personal.client.module.render.*;
import com.personal.client.module.utility.*;
import com.personal.client.module.visuals.*;
import com.personal.client.module.donut.*;
import com.personal.client.module.world.*;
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
		// Combat
		modules.add(new AutoTotem());
		modules.add(new AutoCrystal());
		modules.add(new AnchorMacro());
		modules.add(new DoubleAnchor());
		modules.add(new InvTotem());
		modules.add(new HoverTotem());
		modules.add(new MaceSwap());
		modules.add(new Hitbox());
		modules.add(new ElytraSwap());
		modules.add(new ShieldBreaker());
		modules.add(new Triggerbot());
		modules.add(new MaceBomber());
		modules.add(new AutoArmor());
		// Misc
		modules.add(new Freecam());
		modules.add(new Freelook());
		modules.add(new AutoClicker());
		modules.add(new FastPlace());
		modules.add(new Nametags());
		modules.add(new NameProtect());
		modules.add(new NameChanger());
		modules.add(new PayAlert());
		modules.add(new WeatherNotifier());
		modules.add(new CustomCrosshair());
		modules.add(new StaffList());
		modules.add(new StaffDetector());
		modules.add(new SoundDetector());
		modules.add(new CustomFov());
		modules.add(new Zoom());
		modules.add(new CoordsSnapper());
		modules.add(new AutoWalk());
		modules.add(new AutoMine());
		modules.add(new AfkMine());
		modules.add(new AutoFish());
		modules.add(new AutoEat());
		modules.add(new AutoBridge());
		modules.add(new AntiAfk());
		modules.add(new AutoRespawn());
		modules.add(new InventorySorter());
		modules.add(new MoveAll());
		modules.add(new ItemCounter());
		modules.add(new Waypoints());
		// Render
		modules.add(new StorageEsp());
		modules.add(new BlockFinder());
		modules.add(new AnyBlockEntityEsp());
		modules.add(new HoleEsp());
		modules.add(new Fullbright());
		modules.add(new PlayerEsp());
		modules.add(new MobEsp());
		modules.add(new SpawnerNametags());
		modules.add(new SusChunkDetector());
		modules.add(new ChunkBorders());
		modules.add(new OreEsp());
		modules.add(new XRay());
		modules.add(new LightOverlay());
		modules.add(new SignFrameEsp());
		modules.add(new Trajectories());
		// Visuals
		modules.add(new BlockHighlight());
		modules.add(new HitParticles());
		modules.add(new OreCamouflage());
		// Client
		modules.add(new CoordsHud());
		modules.add(new ModuleList());
		modules.add(new SwingSpeed());
		modules.add(new JumpCircles());
		modules.add(new ConfigShare());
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
