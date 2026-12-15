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
 * Column-style ClickGUI. Each category is its own column with a header you can click to fold it
 * up or down, and drag to move. Inside a column, every module is a row:
 *   left click   = switch the module on/off
 *   right click  = open its drop-down with the keybind and all settings
 * Opening a Screen frees the mouse cursor (the game does that for every menu), so the pointer is
 * free to move and click. Mouse buttons and keys are polled from GLFW inside render(), so the only
 * Screen methods overridden are ones whose signatures have not changed between versions.
 */
public class ClickGuiScreen extends Screen {
	private static final int PANEL_W = 160;
	private static final int HEADER_H = 26;
	private static final int ROW_H = 19;
	private static final int SET_H = 16;
	private static final int SET2_H = 26;

	private static final int BG = 0xE60C0C0F;
	private static final int HEADER = 0xF2111114;
	private static final int ROW = 0x00000000;
	private static final int ROW_HOVER = 0xFF1C1C22;
	private static final int ROW_ON = 0x00000000;
	private static final int SET_BG = 0xFF131318;
	private static final int ACCENT = 0xFFB794FF;
	private static final int TEXT = 0xFFF2F2F6;
	private static final int TEXT_DIM = 0xFF7A7A88;
	private static final int OFF = 0xFF34343E;

	/** One column. Kept in statics so positions and folded state survive closing and reopening the menu. */
	private static final class Panel {
		final Category category;
		int x;
		int y;
		boolean open = true;
		double scroll;
		int contentH;
		int bodyH;
		List<Module> modules = new ArrayList<>();

		Panel(Category category) {
			this.category = category;
		}

		int height() {
			return HEADER_H + (open ? bodyH + 3 : 0);
		}
	}

	/** Draw order: the last panel is on top. */
	private static final List<Panel> PANELS = new ArrayList<>();
	private static boolean placed;
	private static final Set<Module> expanded = new HashSet<>();

	private final Map<Integer, Boolean> keyState = new HashMap<>();
	private boolean prevLeft = true;
	private boolean prevRight = true;
	private boolean leftClick;
	private boolean rightClick;
	private boolean leftHeld;

	private String search = "";
	private boolean searchFocused = false;
	private Module binding = null;

	// slider dragging
	private Setting<?> dragging = null;
	private int dragKind = 0; // 0 = number / hue, 1 = brightness
	private int dragTrackX;
	private int dragTrackW;

	// header press / drag
	private Panel pressedPanel = null;
	private int pressX;
	private int pressY;
	private int dragOffX;
	private int dragOffY;
	private boolean dragMoved;

	private Panel lastHover = null;

	public ClickGuiScreen() {
		super(Component.literal("Sus Client"));
		// Treat keys that are already held (such as the B that opened us) as "not newly pressed".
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
		if (lastHover != null && lastHover.open) {
			lastHover.scroll -= scrollY * 22;
		}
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
		if (w <= 0 || h <= 0) {
			return;
		}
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

	/** Shortens text with ".." so it fits in maxWidth pixels. */
	private String fit(String s, int maxWidth) {
		if (this.font.width(s) <= maxWidth) {
			return s;
		}
		String out = s;
		while (out.length() > 1 && this.font.width(out + "..") > maxWidth) {
			out = out.substring(0, out.length() - 1);
		}
		return out + "..";
	}

	private void switchWidget(GuiGraphics g, int x, int y, boolean on) {
		rr(g, x, y, 22, 11, 5, on ? ACCENT : OFF);
		int knob = on ? x + 12 : x + 1;
		rr(g, knob, y + 1, 9, 9, 4, on ? 0xFF14141A : 0xFFB8B8C4);
	}

	private void boldText(GuiGraphics g, String s, int x, int y, int color) {
		g.drawString(this.font, Component.literal(s).withStyle(net.minecraft.ChatFormatting.BOLD), x, y, color, false);
	}

	/** Small down / right pointing triangle used as the drop-down marker. */
	private void chevron(GuiGraphics g, int x, int y, boolean open, int color) {
		if (open) {
			g.fill(x, y, x + 7, y + 1, color);
			g.fill(x + 1, y + 1, x + 6, y + 2, color);
			g.fill(x + 2, y + 2, x + 5, y + 3, color);
			g.fill(x + 3, y + 3, x + 4, y + 4, color);
		} else {
			g.fill(x, y, x + 1, y + 7, color);
			g.fill(x + 1, y + 1, x + 2, y + 6, color);
			g.fill(x + 2, y + 2, x + 3, y + 5, color);
			g.fill(x + 3, y + 3, x + 4, y + 4, color);
		}
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static double clamp(double v, double lo, double hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	// ------------------------------------------------------------------ layout

	private void ensurePanels() {
		if (PANELS.isEmpty()) {
			for (Category c : Category.values()) {
				PANELS.add(new Panel(c));
			}
			placed = false;
		}
		if (!placed) {
			int n = PANELS.size();
			int gap = 10;
			if (n * PANEL_W + (n - 1) * gap > this.width - 16) {
				gap = Math.max(2, (this.width - 16 - n * PANEL_W) / Math.max(1, n - 1));
			}
			int total = n * PANEL_W + (n - 1) * gap;
			int x = Math.max(8, (this.width - total) / 2);
			for (Panel p : PANELS) {
				p.x = x;
				p.y = 30;
				x += PANEL_W + gap;
			}
			placed = true;
		}
		for (Panel p : PANELS) {
			p.x = (int) clamp(p.x, 0, Math.max(0, this.width - PANEL_W));
			p.y = (int) clamp(p.y, 0, Math.max(0, this.height - HEADER_H));
		}
	}

	private static int rowHeight(Setting<?> s) {
		return (s instanceof NumberSetting || s instanceof ColorSetting) ? SET2_H : SET_H;
	}

	/** Height of the keybind row plus all non-pinned setting rows of a module. */
	private static int settingsHeight(Module m) {
		int h = SET_H;
		for (Setting<?> s : m.settings) {
			if (!s.pinned) {
				h += rowHeight(s);
			}
		}
		return h;
	}

	/** Height of the settings that are always visible under the module row. */
	private static int pinnedHeight(Module m) {
		int h = 0;
		for (Setting<?> s : m.settings) {
			if (s.pinned) {
				h += rowHeight(s);
			}
		}
		return h;
	}

	private static int measure(List<Module> modules) {
		int h = 2;
		for (Module m : modules) {
			h += ROW_H;
			if (pinnedHeight(m) > 0) {
				h += pinnedHeight(m) + 4;
			}
			if (expanded.contains(m)) {
				h += settingsHeight(m) + 4;
			}
			h += 2;
		}
		return h;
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

		ensurePanels();
		pollKeyboard();

		if (!leftHeld) {
			dragging = null;
		} else if (dragging != null) {
			updateSliderDrag(mouseX);
		}
		handleHeaderDrag(mouseX, mouseY);

		// Which modules does each column show right now?
		String q = search.toLowerCase(Locale.ROOT).trim();
		for (Panel p : PANELS) {
			p.modules = new ArrayList<>();
			for (Module m : ModuleManager.INSTANCE.in(p.category)) {
				if (q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q)) {
					p.modules.add(m);
				}
			}
			p.contentH = measure(p.modules);
			int maxBody = Math.max(40, this.height - p.y - HEADER_H - 14);
			p.bodyH = Math.min(p.contentH, maxBody);
			p.scroll = clamp(p.scroll, 0, Math.max(0, p.contentH - p.bodyH));
		}

		// Search box (top centre)
		int sw = 200;
		int sx = (this.width - sw) / 2;
		int sy = 5;
		boolean inSearch = in(mouseX, mouseY, sx, sy, sw, 16);
		if (leftClick) {
			searchFocused = inSearch;
		}

		// Find the top-most column under the mouse; only that one reacts.
		Panel hover = null;
		if (pressedPanel == null && !inSearch) {
			for (int i = PANELS.size() - 1; i >= 0; i--) {
				Panel p = PANELS.get(i);
				if (p.modules.isEmpty()) {
					continue;
				}
				if (in(mouseX, mouseY, p.x, p.y, PANEL_W, p.height())) {
					hover = p;
					break;
				}
			}
		}
		lastHover = hover;
		if (hover != null && (leftClick || rightClick)) {
			PANELS.remove(hover);
			PANELS.add(hover);
		}

		// Background
		g.fill(0, 0, this.width, this.height, 0x70000000);

		// Title and search
		text(g, "SUS", 8, 6, TEXT);
		text(g, "CLIENT", 8 + this.font.width("SUS "), 6, ACCENT);
		rr(g, sx, sy, sw, 16, 4, searchFocused ? 0xFF262B3C : 0xFF1A1D26);
		boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
		String shown = search.isEmpty() && !searchFocused ? "Search modules..." : search + (searchFocused && blink ? "_" : "");
		text(g, shown, sx + 8, sy + 4, search.isEmpty() && !searchFocused ? TEXT_DIM : TEXT);

		// Columns
		for (Panel p : new ArrayList<>(PANELS)) {
			if (!p.modules.isEmpty()) {
				drawPanel(g, p, hover, mouseX, mouseY);
			}
		}

		// Hint line
		String hint = "Left click: toggle   |   Right click or arrow: keybind & settings   |   Drag a header to move   |   B or ESC: close";
		text(g, hint, (this.width - this.font.width(hint)) / 2, this.height - 12, TEXT_DIM);
	}

	private void handleHeaderDrag(int mx, int my) {
		if (pressedPanel == null) {
			return;
		}
		if (leftHeld) {
			if (!dragMoved && (Math.abs(mx - pressX) > 3 || Math.abs(my - pressY) > 3)) {
				dragMoved = true;
			}
			if (dragMoved) {
				pressedPanel.x = mx - dragOffX;
				pressedPanel.y = my - dragOffY;
			}
		} else {
			// Released without moving: it was a click, so fold or unfold the column.
			if (!dragMoved) {
				pressedPanel.open = !pressedPanel.open;
			}
			pressedPanel = null;
		}
	}

	private void updateSliderDrag(int mx) {
		if (dragTrackW <= 0) {
			return;
		}
		double f = clamp((mx - dragTrackX) / (double) dragTrackW, 0, 1);
		if (dragging instanceof NumberSetting n) {
			n.set(n.min + f * (n.max - n.min));
		} else if (dragging instanceof ColorSetting c) {
			float[] hsb = c.hsb();
			if (dragKind == 0) {
				c.setHsb((float) f, hsb[1] == 0f ? 1f : hsb[1], hsb[2]);
			} else {
				c.setHsb(hsb[0], hsb[1], (float) Math.max(0.05, f));
			}
		}
	}

	private void drawPanel(GuiGraphics g, Panel p, Panel hover, int mx, int my) {
		int px = p.x;
		int py = p.y;
		boolean hov = hover == p;

		rr(g, px, py, PANEL_W, p.height(), 3, BG);
		rr(g, px, py, PANEL_W, HEADER_H, 3, HEADER);
		g.fill(px, py + 4, px + 2, py + HEADER_H - 4, ACCENT);
		boldText(g, p.category.label, px + 9, py + 9, TEXT);

		int enabled = 0;
		List<Module> all = ModuleManager.INSTANCE.in(p.category);
		for (Module m : all) {
			if (m.isEnabled()) {
				enabled++;
			}
		}
		String count = enabled + "/" + all.size();
		text(g, count, px + PANEL_W - 22 - this.font.width(count), py + 9, TEXT_DIM);
		chevron(g, px + PANEL_W - 14, py + 11, p.open, TEXT_DIM);

		// Header: press starts a possible drag (a click that does not move folds the column).
		if (hov && in(mx, my, px, py, PANEL_W, HEADER_H)) {
			if (leftClick) {
				pressedPanel = p;
				pressX = mx;
				pressY = my;
				dragOffX = mx - p.x;
				dragOffY = my - p.y;
				dragMoved = false;
			} else if (rightClick) {
				p.open = !p.open;
			}
		}
		if (!p.open) {
			return;
		}

		int top = py + HEADER_H;
		int bx = px + 3;
		int bw = PANEL_W - 6;
		boolean bodyHover = hov && my >= top && my < top + p.bodyH && pressedPanel == null;

		g.enableScissor(px, top, px + PANEL_W, top + p.bodyH);
		int y = top + 2 - (int) p.scroll;
		for (Module m : p.modules) {
			y = drawModule(g, m, bx, y, bw, mx, my, bodyHover);
		}
		g.disableScissor();

		// Scroll bar
		if (p.contentH > p.bodyH && p.bodyH > 0) {
			int barH = Math.max(12, (int) (p.bodyH * (p.bodyH / (double) p.contentH)));
			double range = p.contentH - p.bodyH;
			int barY = top + (int) ((p.bodyH - barH) * (p.scroll / range));
			g.fill(px + PANEL_W - 3, barY, px + PANEL_W - 1, barY + barH, 0xFF3A4260);
		}
	}

	private int drawModule(GuiGraphics g, Module m, int x, int y, int w, int mx, int my, boolean bodyHover) {
		boolean open = expanded.contains(m);
		boolean hover = bodyHover && in(mx, my, x, y, w, ROW_H);
		if (hover) {
			rr(g, x, y, w, ROW_H, 3, ROW_HOVER);
		}

		boolean on = m.isEnabled();
		int pillX = x + w - 44;
		String keyText = m.getKey() == Module.NO_KEY ? null : keyName(m.getKey());
		int keyW = keyText == null ? 0 : this.font.width(keyText) + 6;
		text(g, fit(m.name, pillX - x - 10 - keyW), x + 7, y + 6, on ? TEXT : TEXT_DIM);
		if (keyText != null) {
			text(g, keyText, pillX - 4 - this.font.width(keyText), y + 6, TEXT_DIM);
		}
		switchWidget(g, pillX, y + 4, on);
		chevron(g, x + w - 13, y + 7, open, TEXT_DIM);

		if (hover) {
			boolean onChevron = mx >= x + w - 17;
			if (leftClick) {
				if (onChevron) {
					toggleOpen(m, open);
				} else {
					m.toggle();
				}
			} else if (rightClick) {
				toggleOpen(m, open);
			}
		}
		y += ROW_H;

		int ph = pinnedHeight(m);
		if (ph > 0) {
			rr(g, x + 2, y, w - 4, ph + 4, 3, SET_BG);
			g.fill(x + 2, y + 3, x + 4, y + ph + 1, on ? ACCENT : OFF);
			y += 2;
			for (Setting<?> s : m.settings) {
				if (s.pinned) {
					y = drawSetting(g, s, x + 6, y, w - 12, mx, my, bodyHover);
				}
			}
			y += 2;
		}

		if (open) {
			int sh = settingsHeight(m);
			rr(g, x + 2, y, w - 4, sh + 4, 3, SET_BG);
			y += 2;
			y = drawBindRow(g, m, x + 4, y, w - 8, mx, my, bodyHover);
			for (Setting<?> s : m.settings) {
				if (!s.pinned) {
					y = drawSetting(g, s, x + 4, y, w - 8, mx, my, bodyHover);
				}
			}
			y += 2;
		}
		return y + 2;
	}

	private static void toggleOpen(Module m, boolean open) {
		if (open) {
			expanded.remove(m);
		} else {
			expanded.add(m);
		}
	}

	private int drawBindRow(GuiGraphics g, Module m, int x, int y, int w, int mx, int my, boolean bodyHover) {
		text(g, "Keybind", x + 4, y + 4, TEXT);
		String label = binding == m ? "press a key..." : (m.getKey() == Module.NO_KEY ? "NONE" : keyName(m.getKey()));
		int bw = this.font.width(label) + 12;
		int bx = x + w - bw - 2;
		boolean hover = bodyHover && in(mx, my, bx, y + 1, bw, SET_H - 2);
		rr(g, bx, y + 1, bw, SET_H - 2, 4, binding == m ? 0xFF3A4570 : (hover ? 0xFF2A2F42 : 0xFF222636));
		text(g, label, bx + 6, y + 4, binding == m ? TEXT : ACCENT);
		if (hover) {
			if (leftClick) {
				binding = m;
			} else if (rightClick) {
				m.setKey(Module.NO_KEY);
			}
		}
		return y + SET_H;
	}

	private int drawSetting(GuiGraphics g, Setting<?> s, int x, int y, int w, int mx, int my, boolean bodyHover) {
		int h = rowHeight(s);
		boolean hover = bodyHover && in(mx, my, x, y, w, h);
		if (hover && !(s instanceof NumberSetting) && !(s instanceof ColorSetting)) {
			rr(g, x, y, w, h, 3, ROW_HOVER);
		}

		if (s instanceof BoolSetting b) {
			text(g, fit(s.name, w - 38), x + 4, y + 4, TEXT);
			switchWidget(g, x + w - 28, y + 2, b.get());
			if (hover && leftClick) {
				b.toggle();
			}
		} else if (s instanceof ModeSetting ms) {
			String label = ms.get();
			int bw = this.font.width(label) + 12;
			text(g, fit(s.name, w - bw - 12), x + 4, y + 4, TEXT);
			text(g, label, x + w - bw + 4, y + 4, ACCENT);
			if (hover && leftClick) {
				ms.cycle();
			}
		} else if (s instanceof NumberSetting n) {
			String val = n.step >= 1 ? String.valueOf(n.intValue()) : String.format(Locale.ROOT, "%.2f", n.get());
			text(g, fit(s.name, w - this.font.width(val) - 14), x + 4, y + 3, TEXT);
			text(g, val, x + w - 4 - this.font.width(val), y + 3, TEXT_DIM);
			int tx = x + 6;
			int tw = w - 12;
			int ty = y + 17;
			double frac = (n.get() - n.min) / (n.max - n.min);
			rr(g, tx, ty, tw, 4, 2, OFF);
			rr(g, tx, ty, Math.max(4, (int) (tw * frac)), 4, 2, ACCENT);
			rr(g, tx + (int) (tw * frac) - 3, ty - 2, 6, 8, 3, 0xFFFFFFFF);
			if (hover && leftClick && my >= y + 10) {
				dragging = n;
				dragKind = 0;
				dragTrackX = tx;
				dragTrackW = tw;
				updateSliderDrag(mx);
			}
		} else if (s instanceof ColorSetting c) {
			text(g, fit(s.name, w - 30), x + 4, y + 3, TEXT);
			rr(g, x + w - 22, y + 3, 16, 10, 3, 0xFF000000 | c.get());
			int tw = (w - 12 - 8) / 2;
			int tx = x + 6;
			int bx = tx + tw + 8;
			int ty = y + 16;
			float[] hsb = c.hsb();
			for (int i = 0; i < tw; i += 3) {
				int col = Color.HSBtoRGB(i / (float) tw, 1f, 1f) | 0xFF000000;
				g.fill(tx + i, ty, Math.min(tx + i + 3, tx + tw), ty + 6, col);
			}
			int hx = tx + (int) (hsb[0] * tw);
			g.fill(hx - 1, ty - 2, hx + 1, ty + 8, 0xFFFFFFFF);
			for (int i = 0; i < tw; i += 3) {
				int v = (int) (255 * (i / (float) tw));
				g.fill(bx + i, ty, Math.min(bx + i + 3, bx + tw), ty + 6, 0xFF000000 | (v << 16) | (v << 8) | v);
			}
			int vx = bx + (int) (hsb[2] * tw);
			g.fill(vx - 1, ty - 2, vx + 1, ty + 8, 0xFFFFFFFF);

			if (hover && leftClick && my >= y + 10) {
				if (in(mx, my, tx - 3, y + 10, tw + 6, 16)) {
					dragging = c;
					dragKind = 0;
					dragTrackX = tx;
					dragTrackW = tw;
					updateSliderDrag(mx);
				} else if (in(mx, my, bx - 3, y + 10, tw + 6, 16)) {
					dragging = c;
					dragKind = 1;
					dragTrackX = bx;
					dragTrackW = tw;
					updateSliderDrag(mx);
				}
			}
		}
		return y + h;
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
