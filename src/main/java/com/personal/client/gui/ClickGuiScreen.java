package com.personal.client.gui;

import com.personal.client.config.Config;
import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.module.ModuleManager;
import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ColorSetting;
import com.personal.client.setting.ModeSetting;
import com.personal.client.setting.NumberSetting;
import com.personal.client.setting.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Immediate-mode ClickGUI. All mouse/keyboard input is polled from GLFW inside render(), so the
 * only Screen methods overridden are ones whose signatures have not changed between versions.
 */
public class ClickGuiScreen extends Screen {
	private static final int PANEL_W = 460;
	private static final int PANEL_H = 310;
	private static final int SIDEBAR_W = 104;

	private static final int BG = 0xF2101218;
	private static final int SIDEBAR = 0xFF14171E;
	private static final int ROW = 0xFF1A1D26;
	private static final int ROW_HOVER = 0xFF212532;
	private static final int ROW_OPEN = 0xFF171A22;
	private static final int ACCENT = 0xFF6C8CFF;
	private static final int TEXT = 0xFFE8EAF0;
	private static final int TEXT_DIM = 0xFF8A90A0;
	private static final int OFF = 0xFF2C3040;

	private static Category selected = Category.RENDER;
	private static final Set<Module> expanded = new HashSet<>();
	private static double scroll = 0;

	private final Map<Integer, Boolean> keyState = new HashMap<>();
	private boolean prevLeft = true;
	private boolean prevRight = true;
	private boolean leftClick;
	private boolean rightClick;
	private boolean leftHeld;

	private String search = "";
	private boolean searchFocused = false;
	private Module binding = null;
	private Setting<?> dragging = null;
	private int dragKind = 0; // 0 = number/hue, 1 = brightness
	private double contentHeight = 0;

	public ClickGuiScreen() {
		super(Component.literal("Sus Client"));
		// Treat keys that are already held (such as the P that opened us) as "not newly pressed".
		long w = GLFW.glfwGetCurrentContext();
		for (int k = 32; k <= 348; k++) {
			keyState.put(k, w != 0L && GLFW.glfwGetKey(w, k) == GLFW.GLFW_PRESS);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return binding == null && !searchFocused;
	}

	@Override
	public void removed() {
		ModuleManager.INSTANCE.latchMenuKey();
		Config.save();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll -= scrollY * 22;
		return true;
	}

	// ------------------------------------------------------------------ input helpers

	private boolean keyEdge(int key) {
		long w = GLFW.glfwGetCurrentContext();
		boolean down = w != 0L && GLFW.glfwGetKey(w, key) == GLFW.GLFW_PRESS;
		boolean was = keyState.getOrDefault(key, false);
		keyState.put(key, down);
		return down && !was;
	}

	private boolean mouseDown(int button) {
		long w = GLFW.glfwGetCurrentContext();
		return w != 0L && GLFW.glfwGetMouseButton(w, button) == GLFW.GLFW_PRESS;
	}

	private void pollKeyboard() {
		if (binding != null) {
			for (int k = 32; k <= 348; k++) {
				if (keyEdge(k)) {
					if (k == GLFW.GLFW_KEY_ESCAPE) {
						binding = null;
					} else if (k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) {
						binding.setKey(Module.NO_KEY);
						binding = null;
					} else {
						binding.setKey(k);
						binding = null;
					}
					break;
				}
			}
			return;
		}

		if (searchFocused) {
			if (keyEdge(GLFW.GLFW_KEY_ESCAPE) || keyEdge(GLFW.GLFW_KEY_ENTER)) {
				searchFocused = false;
			}
			if (keyEdge(GLFW.GLFW_KEY_BACKSPACE) && !search.isEmpty()) {
				search = search.substring(0, search.length() - 1);
			}
			for (int k = GLFW.GLFW_KEY_A; k <= GLFW.GLFW_KEY_Z; k++) {
				if (keyEdge(k) && search.length() < 24) {
					search += (char) ('a' + (k - GLFW.GLFW_KEY_A));
				}
			}
			for (int k = GLFW.GLFW_KEY_0; k <= GLFW.GLFW_KEY_9; k++) {
				if (keyEdge(k) && search.length() < 24) {
					search += (char) ('0' + (k - GLFW.GLFW_KEY_0));
				}
			}
			if (keyEdge(GLFW.GLFW_KEY_SPACE) && search.length() < 24) {
				search += ' ';
			}
			return;
		}

		// Not typing: the menu key closes the menu.
		if (keyEdge(ModuleManager.INSTANCE.menuKey)) {
			onClose();
		}
	}

	// ------------------------------------------------------------------ drawing helpers

	private static void rr(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
		r = Math.min(r, Math.min(w, h) / 2);
		for (int i = 0; i < r; i++) {
			double dy = r - i - 0.5;
			int dx = (int) Math.round(r - Math.sqrt(r * r - dy * dy));
			g.fill(x + dx, y + i, x + w - dx, y + i + 1, color);
			g.fill(x + dx, y + h - 1 - i, x + w - dx, y + h - i, color);
		}
		g.fill(x, y + r, x + w, y + h - r, color);
	}

	private void text(GuiGraphics g, String s, int x, int y, int color) {
		g.drawString(this.font, s, x, y, color, false);
	}

	private void switchWidget(GuiGraphics g, int x, int y, boolean on) {
		rr(g, x, y, 24, 12, 6, on ? ACCENT : OFF);
		int knob = on ? x + 13 : x + 1;
		rr(g, knob, y + 1, 10, 10, 5, 0xFFFFFFFF);
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		leftHeld = mouseDown(0);
		boolean r = mouseDown(1);
		leftClick = leftHeld && !prevLeft;
		rightClick = r && !prevRight;
		prevLeft = leftHeld;
		prevRight = r;
		if (!leftHeld) {
			dragging = null;
		}
		pollKeyboard();

		int px = (this.width - PANEL_W) / 2;
		int py = (this.height - PANEL_H) / 2;

		g.fill(0, 0, this.width, this.height, 0x88000000);
		rr(g, px, py, PANEL_W, PANEL_H, 6, BG);
		rr(g, px, py, SIDEBAR_W, PANEL_H, 6, SIDEBAR);
		g.fill(px + SIDEBAR_W - 6, py, px + SIDEBAR_W, py + PANEL_H, SIDEBAR);

		// Sidebar: title and tabs
		text(g, "SUS", px + 14, py + 14, TEXT);
		text(g, "CLIENT", px + 14, py + 25, ACCENT);
		int ty = py + 50;
		for (Category c : Category.values()) {
			boolean sel = c == selected && search.isEmpty();
			boolean hover = in(mouseX, mouseY, px + 8, ty, SIDEBAR_W - 16, 22);
			if (sel) {
				rr(g, px + 8, ty, SIDEBAR_W - 16, 22, 4, 0xFF222638);
				g.fill(px + 8, ty + 4, px + 10, ty + 18, ACCENT);
			} else if (hover) {
				rr(g, px + 8, ty, SIDEBAR_W - 16, 22, 4, 0xFF1B1F2B);
			}
			text(g, c.label, px + 18, ty + 7, sel ? TEXT : TEXT_DIM);
			if (hover && leftClick) {
				selected = c;
				search = "";
				scroll = 0;
			}
			ty += 26;
		}
		text(g, "P / ESC to close", px + 10, py + PANEL_H - 36, TEXT_DIM);
		text(g, "Right-click a bind", px + 10, py + PANEL_H - 24, TEXT_DIM);
		text(g, "to clear it", px + 10, py + PANEL_H - 14, TEXT_DIM);

		// Search box
		int cx = px + SIDEBAR_W + 10;
		int cw = PANEL_W - SIDEBAR_W - 20;
		int sy = py + 10;
		boolean searchHover = in(mouseX, mouseY, cx, sy, cw, 20);
		rr(g, cx, sy, cw, 20, 4, searchFocused ? 0xFF262B3C : 0xFF1A1D26);
		String shown = search.isEmpty() && !searchFocused ? "Search modules..." : search + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
		text(g, shown, cx + 8, sy + 6, search.isEmpty() && !searchFocused ? TEXT_DIM : TEXT);
		if (leftClick) {
			searchFocused = searchHover;
		}

		// Module list viewport
		int vy = sy + 28;
		int vh = py + PANEL_H - 10 - vy;
		scroll = Math.max(0, Math.min(scroll, Math.max(0, contentHeight - vh)));

		List<Module> list = new ArrayList<>();
		String q = search.toLowerCase(Locale.ROOT).trim();
		for (Module m : ModuleManager.INSTANCE.modules) {
			if (q.isEmpty() ? m.category == selected : m.name.toLowerCase(Locale.ROOT).contains(q)) {
				list.add(m);
			}
		}

		g.enableScissor(cx, vy, cx + cw, vy + vh);
		int y = vy - (int) scroll;
		boolean mouseInView = in(mouseX, mouseY, cx, vy, cw, vh);
		for (Module m : list) {
			y = drawModule(g, m, cx, y, cw, mouseX, mouseY, mouseInView);
			y += 4;
		}
		g.disableScissor();
		contentHeight = (y + (int) scroll) - vy;
		if (list.isEmpty()) {
			text(g, "No modules found", cx + 4, vy + 6, TEXT_DIM);
		}
	}

	private int drawModule(GuiGraphics g, Module m, int x, int y, int w, int mx, int my, boolean mouseInView) {
		boolean open = expanded.contains(m);
		int h = 24;
		boolean hover = mouseInView && in(mx, my, x, y, w, h);
		rr(g, x, y, w, h, 4, hover ? ROW_HOVER : ROW);

		// accent bar when enabled
		if (m.isEnabled()) {
			g.fill(x, y + 5, x + 2, y + h - 5, ACCENT);
		}
		text(g, m.name, x + 10, y + 8, m.isEnabled() ? TEXT : 0xFFB4B9C8);

		// switch
		int swX = x + w - 34;
		int swY = y + 6;
		switchWidget(g, swX, swY, m.isEnabled());

		// keybind button
		String bindText = binding == m ? "..." : (m.getKey() == Module.NO_KEY ? "NONE" : keyName(m.getKey()));
		int bw = this.font.width(bindText) + 12;
		int bx = swX - bw - 8;
		boolean bindHover = mouseInView && in(mx, my, bx, y + 4, bw, 16);
		rr(g, bx, y + 4, bw, 16, 4, binding == m ? 0xFF3A4570 : (bindHover ? 0xFF2A2F42 : 0xFF222636));
		text(g, bindText, bx + 6, y + 8, binding == m ? TEXT : TEXT_DIM);

		if (hover) {
			if (leftClick) {
				if (in(mx, my, swX - 2, swY - 2, 28, 16)) {
					m.toggle();
				} else if (bindHover) {
					binding = m;
				} else {
					toggleExpanded(m, open);
				}
			} else if (rightClick) {
				if (bindHover) {
					m.setKey(Module.NO_KEY);
				} else {
					toggleExpanded(m, open);
				}
			}
		}
		y += h;

		if (open) {
			if (!m.description.isEmpty()) {
				rr(g, x, y, w, 16, 3, ROW_OPEN);
				text(g, m.description, x + 10, y + 4, TEXT_DIM);
				y += 16;
			}
			for (Setting<?> s : m.settings) {
				y = drawSetting(g, s, x, y, w, mx, my, mouseInView);
			}
		}
		return y;
	}

	private void toggleExpanded(Module m, boolean open) {
		if (open) {
			expanded.remove(m);
		} else {
			expanded.add(m);
		}
	}

	private int drawSetting(GuiGraphics g, Setting<?> s, int x, int y, int w, int mx, int my, boolean mouseInView) {
		int h = 20;
		rr(g, x, y, w, h, 3, ROW_OPEN);
		text(g, s.name, x + 14, y + 6, TEXT);
		boolean hover = mouseInView && in(mx, my, x, y, w, h);

		if (s instanceof BoolSetting b) {
			int sx = x + w - 34;
			switchWidget(g, sx, y + 4, b.get());
			if (hover && leftClick) {
				b.toggle();
			}
		} else if (s instanceof ModeSetting ms) {
			String label = ms.get();
			int bw = this.font.width(label) + 14;
			int bx = x + w - bw - 8;
			rr(g, bx, y + 2, bw, 16, 4, hover ? 0xFF2A2F42 : 0xFF222636);
			text(g, label, bx + 7, y + 6, ACCENT);
			if (hover && leftClick) {
				ms.cycle();
			}
		} else if (s instanceof NumberSetting n) {
			int trackW = 120;
			int tx = x + w - trackW - 50;
			int ty = y + 8;
			double frac = (n.get() - n.min) / (n.max - n.min);
			rr(g, tx, ty, trackW, 4, 2, OFF);
			rr(g, tx, ty, Math.max(4, (int) (trackW * frac)), 4, 2, ACCENT);
			rr(g, tx + (int) (trackW * frac) - 3, y + 6, 6, 8, 3, 0xFFFFFFFF);
			String val = n.step >= 1 ? String.valueOf(n.intValue()) : String.format(Locale.ROOT, "%.2f", n.get());
			text(g, val, x + w - 40, y + 6, TEXT_DIM);
			if (hover && leftClick && in(mx, my, tx - 4, y, trackW + 8, h)) {
				dragging = n;
			}
			if (dragging == n && leftHeld) {
				double f = Math.max(0, Math.min(1, (mx - tx) / (double) trackW));
				n.set(n.min + f * (n.max - n.min));
			}
		} else if (s instanceof ColorSetting c) {
			int trackW = 90;
			int tx = x + w - trackW * 2 - 40;
			int ty = y + 6;
			float[] hsb = c.hsb();
			// hue slider painted in segments
			for (int i = 0; i < trackW; i += 3) {
				int col = Color.HSBtoRGB(i / (float) trackW, 1f, 1f) | 0xFF000000;
				g.fill(tx + i, ty, Math.min(tx + i + 3, tx + trackW), ty + 8, col);
			}
			g.fill(tx + (int) (hsb[0] * trackW) - 1, ty - 2, tx + (int) (hsb[0] * trackW) + 1, ty + 10, 0xFFFFFFFF);
			// brightness slider
			int bx = tx + trackW + 10;
			for (int i = 0; i < trackW; i += 3) {
				int v = (int) (255 * (i / (float) trackW));
				g.fill(bx + i, ty, Math.min(bx + i + 3, bx + trackW), ty + 8, 0xFF000000 | (v << 16) | (v << 8) | v);
			}
			g.fill(bx + (int) (hsb[2] * trackW) - 1, ty - 2, bx + (int) (hsb[2] * trackW) + 1, ty + 10, 0xFFFFFFFF);
			// preview
			rr(g, x + w - 24, y + 4, 14, 12, 3, 0xFF000000 | c.get());

			if (hover && leftClick) {
				if (in(mx, my, tx - 3, y, trackW + 6, h)) {
					dragging = c;
					dragKind = 0;
				} else if (in(mx, my, bx - 3, y, trackW + 6, h)) {
					dragging = c;
					dragKind = 1;
				}
			}
			if (dragging == c && leftHeld) {
				if (dragKind == 0) {
					float hue = (float) Math.max(0, Math.min(1, (mx - tx) / (double) trackW));
					c.setHsb(hue, Math.max(hsb[1], 0.0f) == 0 ? 1f : hsb[1], hsb[2]);
				} else {
					float br = (float) Math.max(0.05, Math.min(1, (mx - bx) / (double) trackW));
					c.setHsb(hsb[0], hsb[1], br);
				}
			}
		}
		return y + h + 1;
	}

	private static String keyName(int key) {
		String name = GLFW.glfwGetKeyName(key, 0);
		if (name != null) {
			return name.toUpperCase(Locale.ROOT);
		}
		return switch (key) {
			case GLFW.GLFW_KEY_SPACE -> "SPACE";
			case GLFW.GLFW_KEY_LEFT_SHIFT -> "LSHIFT";
			case GLFW.GLFW_KEY_RIGHT_SHIFT -> "RSHIFT";
			case GLFW.GLFW_KEY_LEFT_CONTROL -> "LCTRL";
			case GLFW.GLFW_KEY_RIGHT_CONTROL -> "RCTRL";
			case GLFW.GLFW_KEY_LEFT_ALT -> "LALT";
			case GLFW.GLFW_KEY_RIGHT_ALT -> "RALT";
			case GLFW.GLFW_KEY_TAB -> "TAB";
			case GLFW.GLFW_KEY_ENTER -> "ENTER";
			case GLFW.GLFW_KEY_UP -> "UP";
			case GLFW.GLFW_KEY_DOWN -> "DOWN";
			case GLFW.GLFW_KEY_LEFT -> "LEFT";
			case GLFW.GLFW_KEY_RIGHT -> "RIGHT";
			case GLFW.GLFW_KEY_INSERT -> "INS";
			case GLFW.GLFW_KEY_HOME -> "HOME";
			case GLFW.GLFW_KEY_END -> "END";
			case GLFW.GLFW_KEY_PAGE_UP -> "PGUP";
			case GLFW.GLFW_KEY_PAGE_DOWN -> "PGDN";
			default -> {
				if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) {
					yield "F" + (key - GLFW.GLFW_KEY_F1 + 1);
				}
				yield "KEY" + key;
			}
		};
	}
}
