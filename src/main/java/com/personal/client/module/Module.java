package com.personal.client.module;

import com.personal.client.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
	public static final int NO_KEY = -1;

	protected final Minecraft mc = Minecraft.getInstance();

	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting<?>> settings = new ArrayList<>();

	private boolean enabled;
	private int key = NO_KEY;

	protected Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	protected <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	/** Like add(), but the setting is always visible under the module row in the menu. */
	protected <S extends Setting<?>> S addPinned(S setting) {
		setting.pinned = true;
		return add(setting);
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean value) {
		if (enabled == value) {
			return;
		}
		enabled = value;
		if (value) {
			onEnable();
		} else {
			onDisable();
		}
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public int getKey() {
		return key;
	}

	public void setKey(int key) {
		this.key = key;
	}

	/** Text shown after the name in the module list, or null. */
	public String getHudInfo() {
		return null;
	}

	public void onEnable() {
	}

	public void onDisable() {
	}

	/** Called every client tick while enabled and in a world. */
	public void onTick() {
	}

	/** Called every frame while enabled, to add boxes via {@link com.personal.client.render.RenderUtil}. */
	public void onRender3D(float partialTick) {
	}

	/** Called every frame while enabled, after the world, for 2D text/overlays. */
	public void onRenderHud(GuiGraphics graphics, float partialTick) {
	}
}
