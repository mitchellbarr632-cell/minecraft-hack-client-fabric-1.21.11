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
import net.minecraft.ChatFormatting;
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
 * A row of floating panels, one per category, plus a Themes panel. Drag a header to move a panel,
 * click a header to fold it, left click a module to toggle it, right click (or the arrow) for its
 * settings, mouse wheel to scroll a tall panel.
 *
 * Mouse buttons and keys are polled from GLFW inside render(); only the scroll wheel is a Screen override.
 */
public class ClickGuiScreen extends Screen {
	private static final int HEAD_H = 19;
	private static final int ROW_H = 15;
	private static final int GAP = 6;

	private static final int BG = 0xE80F0F14;
	private static final int HEAD_BG = 0xF0181820;
	private static final int SUB_BG = 0xFF0B0B0F;
	private static final int LINE = 0xFF24242C;
	private static final int TEXT = 0xFFEDEDF2;
	private static final int DIM = 0xFF86868F;

	private static final class Panel {
		final Category category; // null = themes or favourites panel
		final boolean favs;
		final String title;
		int x;
		int y;
		boolean open = true;
		double scroll;
		double contentH;
		int bodyH;

		Panel(Category c, String title) {
			this(c, title, false);
		}

		Panel(Category c, String title, boolean favs) {
			this.category = c;
			this.title = title;
			this.favs = favs;
		}
	}

	private static final List<Panel> PANELS = new ArrayList<>();
	private static final Set<Module> EXPANDED = new HashSet<>();
	private static int laidOutWidth = -1;
	private static int laidOutPw = -1;

	private int pw = 108;
	private int lastMx;
	private int lastMy;
	private boolean leftHeld;
	private boolean leftClick;
	private boolean rightClick;
	private boolean prevLeft = true;
	private boolean prevRight = true;
	private final Map<Integer, Boolean> keyState = new HashMap<>();

	private String search = "";
	private boolean searchFocused;
	private Module binding;
	private Object lastHover;

	private Panel dragPanel;
	private boolean dragMoved;
	private int dragStartX;
	private int dragStartY;
	private int dragOffX;
	private int dragOffY;
	private Panel topPanel; // panel under the mouse this frame

	private Object dragTarget; // NumberSetting, ColorSetting or a Theme marker
	private int dragKind;
	private int dragTrackX;
	private int dragTrackW;

	private String tooltip;

	public ClickGuiScreen() {
		super(Component.literal("Sus Client"));
		long w = GLFW.glfwGetCurrentContext();
		for (int k = 32; k <= 348; k++) {
			keyState.put(k, w != 0L && GLFW.glfwGetKey(w, k) == GLFW.GLFW_PRESS);
		}
		if (PANELS.isEmpty()) {
			for (Category c : Category.values()) {
				PANELS.add(new Panel(c, c.label));
			}
			PANELS.add(new Panel(null, "Themes"));
			PANELS.add(new Panel(null, "Favourites", true));
		}
		Sounds.open();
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
		Sounds.close();
		ModuleManager.INSTANCE.latchMenuKey();
		Config.save();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (Theme.layout != 0) {
			wScroll -= scrollY * 22;
			return true;
		}
		Panel p = panelAt((int) mouseX, (int) mouseY);
		if (p != null) {
			p.scroll -= scrollY * 22;
		}
		return true;
	}

	// ------------------------------------------------------------------ helpers

	private static boolean in(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static double clamp(double v, double lo, double hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private boolean mouseDown(int button) {
		long w = GLFW.glfwGetCurrentContext();
		return w != 0L && GLFW.glfwGetMouseButton(w, button) == GLFW.GLFW_PRESS;
	}

	private boolean keyEdge(int key) {
		long w = GLFW.glfwGetCurrentContext();
		boolean down = w != 0L && GLFW.glfwGetKey(w, key) == GLFW.GLFW_PRESS;
		boolean was = keyState.getOrDefault(key, false);
		keyState.put(key, down);
		return down && !was;
	}

	/** Menu text is drawn a bit smaller than vanilla so names fit their rows. */
	private static final float S = 0.8f;
	private static final long PAUSE_MS = 1000;
	private static final double SCROLL_PX_PER_SEC = 28.0;
	private int marqueeKey;
	private long marqueeStart;

	private int tw(String s) {
		return (int) Math.ceil(this.font.width(s) * S);
	}

	private void drawScaled(GuiGraphics g, Component c, int x, int y, int color) {
		g.pose().pushMatrix();
		g.pose().translate(x, y + 1);
		g.pose().scale(S, S);
		g.drawString(this.font, c, 0, 0, color, false);
		g.pose().popMatrix();
	}

	private void text(GuiGraphics g, String s, int x, int y, int color) {
		drawScaled(g, Component.literal(s), x, y, color);
	}

	private void bold(GuiGraphics g, String s, int x, int y, int color) {
		drawScaled(g, Component.literal(s).withStyle(ChatFormatting.BOLD), x, y, color);
	}

	private String fit(String s, int maxWidth) {
		if (tw(s) <= maxWidth) {
			return s;
		}
		String out = s;
		while (out.length() > 1 && tw(out + "..") > maxWidth) {
			out = out.substring(0, out.length() - 1);
		}
		return out + "..";
	}

	/**
	 * Text that never leaves its box. Too long and not hovered: shortened with "..".
	 * Too long and hovered: the full text slides to the end and back, pausing 1s at each side.
	 */
	private void label(GuiGraphics g, String s, int x, int y, int maxW, int color, boolean hover, boolean right) {
		if (maxW < 4) {
			return;
		}
		int w = tw(s);
		if (w <= maxW) {
			text(g, s, right ? x + maxW - w : x, y, color);
			return;
		}
		if (!hover) {
			text(g, fit(s, maxW), x, y, color);
			return;
		}
		int key = s.hashCode() * 31 + x;
		long now = System.currentTimeMillis();
		if (key != marqueeKey) {
			marqueeKey = key;
			marqueeStart = now;
		}
		double overflow = w - maxW + 2;
		double travel = Math.max(400.0, overflow / SCROLL_PX_PER_SEC * 1000.0);
		double period = 2 * (PAUSE_MS + travel);
		double t = (now - marqueeStart) % (long) period;
		double off;
		if (t < PAUSE_MS) {
			off = 0;
		} else if (t < PAUSE_MS + travel) {
			off = overflow * (t - PAUSE_MS) / travel;
		} else if (t < 2 * PAUSE_MS + travel) {
			off = overflow;
		} else {
			off = overflow * (1.0 - (t - 2 * PAUSE_MS - travel) / travel);
		}
		g.enableScissor(x, y - 1, x + maxW, y + 11);
		text(g, s, (int) Math.round(x - off), y, color);
		g.disableScissor();
	}

	private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
		g.fill(x, y, x + w, y + 1, color);
		g.fill(x, y + h - 1, x + w, y + h, color);
		g.fill(x, y, x + 1, y + h, color);
		g.fill(x + w - 1, y, x + w, y + h, color);
	}

	private static void checkbox(GuiGraphics g, int x, int y, boolean on, int accent) {
		outline(g, x, y, 9, 9, on ? accent : 0xFF4A4A55);
		if (on) {
			g.fill(x + 2, y + 2, x + 7, y + 7, accent);
		}
	}

	private static final String[] STAR = {
		"...#...",
		"..###..",
		"#######",
		".#####.",
		"..###..",
		".##.##.",
		".#...#.",
	};

	private static void star(GuiGraphics g, int x, int y, int color) {
		for (int r = 0; r < STAR.length; r++) {
			for (int c = 0; c < STAR[r].length(); c++) {
				if (STAR[r].charAt(c) == '#') {
					g.fill(x + c, y + r, x + c + 1, y + r + 1, color);
				}
			}
		}
	}

	/** Small arrow: open = pointing down, closed = pointing right. */
	private static void chevron(GuiGraphics g, int x, int y, boolean open, int color) {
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

	private Panel panelAt(int mx, int my) {
		for (int i = PANELS.size() - 1; i >= 0; i--) {
			Panel p = PANELS.get(i);
			int h = HEAD_H + (p.open ? p.bodyH : 0);
			if (in(mx, my, p.x, p.y, pw, h)) {
				return p;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ keyboard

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
				if (keyEdge(k) && search.length() < 22) {
					search += (char) ('a' + (k - GLFW.GLFW_KEY_A));
				}
			}
			for (int k = GLFW.GLFW_KEY_0; k <= GLFW.GLFW_KEY_9; k++) {
				if (keyEdge(k) && search.length() < 22) {
					search += (char) ('0' + (k - GLFW.GLFW_KEY_0));
				}
			}
			if (keyEdge(GLFW.GLFW_KEY_SPACE) && search.length() < 22) {
				search += ' ';
			}
			return;
		}
		if (keyEdge(ModuleManager.INSTANCE.menuKey)) {
			onClose();
			return;
		}
		if (keyEdge(GLFW.GLFW_KEY_SLASH)) {
			searchFocused = true;
		}
	}

	// ------------------------------------------------------------------ render

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
		lastMx = mouseX;
		lastMy = mouseY;
		leftHeld = mouseDown(0);
		boolean r = mouseDown(1);
		leftClick = leftHeld && !prevLeft;
		rightClick = r && !prevRight;
		prevLeft = leftHeld;
		prevRight = r;
		tooltip = null;

		int n = PANELS.size();
		pw = (int) clamp((this.width - 16 - GAP * (n - 1)) / (double) n, 60, 108);
		if (laidOutWidth != this.width || laidOutPw != pw) {
			layoutPanels();
			laidOutWidth = this.width;
			laidOutPw = pw;
		}

		pollKeyboard();
		if (!leftHeld) {
			dragTarget = null;
			if (dragPanel != null && !dragMoved) {
				dragPanel.open = !dragPanel.open; // a click on the header folds the panel
			}
			dragPanel = null;
		} else {
			if (dragTarget != null) {
				updateDrag(mouseX);
			}
			if (dragPanel != null) {
				if (Math.abs(mouseX - dragStartX) > 3 || Math.abs(mouseY - dragStartY) > 3) {
					dragMoved = true;
				}
				dragPanel.x = (int) clamp(mouseX - dragOffX, 0, Math.max(0, this.width - pw));
				dragPanel.y = (int) clamp(mouseY - dragOffY, 0, Math.max(0, this.height - HEAD_H));
			}
		}

		int accent = Theme.argb();
		g.fill(0, 0, this.width, this.height, 0x70000000);

		drawSearch(g, accent);

		if (Theme.layout == 0) {
			topPanel = dragPanel != null ? dragPanel : panelAt(mouseX, mouseY);
			for (Panel p : new ArrayList<>(PANELS)) {
				drawPanel(g, p, accent);
			}
		} else {
			drawWindow(g, accent);
		}

		if (tooltip != null) {
			int w = tw(tooltip);
			int x = (int) clamp(lastMx + 10, 4, this.width - w - 12);
			int y = (int) clamp(lastMy + 12, 4, this.height - 16);
			g.fill(x - 4, y - 3, x + w + 4, y + 11, 0xF0000000);
			outline(g, x - 4, y - 3, w + 8, 14, LINE);
			text(g, tooltip, x, y, TEXT);
		}
	}

	private void layoutPanels() {
		int n = PANELS.size();
		int total = pw * n + GAP * (n - 1);
		int x = Math.max(2, (this.width - total) / 2);
		for (Panel p : PANELS) {
			p.x = x;
			p.y = 34;
			x += pw + GAP;
		}
	}

	private void drawSearch(GuiGraphics g, int accent) {
		int w = 170;
		int x = this.width / 2 - w / 2;
		int y = 8;
		boolean over = in(lastMx, lastMy, x, y, w, 18);
		if (leftClick) {
			searchFocused = over;
		}
		g.fill(x, y, x + w, y + 18, BG);
		outline(g, x, y, w, 18, searchFocused ? accent : LINE);
		boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
		String shown;
		int col;
		if (search.isEmpty() && !searchFocused) {
			shown = "SEARCH MODULES...";
			col = DIM;
		} else {
			shown = search.toUpperCase(Locale.ROOT) + (searchFocused && blink ? "_" : "");
			col = TEXT;
		}
		label(g, shown, x + 8, y + 5, w - 16, col, false, false);
	}

	private List<Module> modulesFor(Category c) {
		List<Module> all = ModuleManager.INSTANCE.in(c);
		String q = search.toLowerCase(Locale.ROOT).trim();
		if (q.isEmpty()) {
			return all;
		}
		List<Module> out = new ArrayList<>();
		for (Module m : all) {
			if (m.name.toLowerCase(Locale.ROOT).contains(q)) {
				out.add(m);
			}
		}
		return out;
	}

	private List<Module> favModules() {
		String q = search.toLowerCase(Locale.ROOT).trim();
		List<Module> out = new ArrayList<>();
		for (Module m : ModuleManager.INSTANCE.modules) {
			if (Theme.favourites.contains(m.name) && (q.isEmpty() || m.name.toLowerCase(Locale.ROOT).contains(q))) {
				out.add(m);
			}
		}
		return out;
	}

	private List<Module> allMatching() {
		String q = search.toLowerCase(Locale.ROOT).trim();
		List<Module> out = new ArrayList<>();
		for (Module m : ModuleManager.INSTANCE.modules) {
			if (m.name.toLowerCase(Locale.ROOT).contains(q)) {
				out.add(m);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ tabs / spotlight layouts

	private static final String[] TABS = {"Favourites", "Combat", "Misc", "Render", "Visuals", "Client", "Themes"};
	private static int tab = 1;
	private double wScroll;
	private double wContentH;

	private void selectTab(int i) {
		if (tab != i) {
			tab = i;
			wScroll = 0;
		}
	}

	private void drawWindow(GuiGraphics g, int accent) {
		boolean spot = Theme.layout == 2;
		int w = Math.min(spot ? 340 : 560, this.width - 24);
		int h = Math.min(this.height - 50, spot ? 380 : 330);
		int x = (this.width - w) / 2;
		int y = 34;
		g.fill(x, y, x + w, y + h, BG);
		outline(g, x, y, w, h, Theme.withAlpha(90));

		int cx;
		int cy;
		int cw;
		int ch;
		if (!spot) {
			int side = 104;
			g.fill(x + 1, y + 1, x + side, y + h - 1, HEAD_BG);
			g.fill(x + side, y + 1, x + side + 1, y + h - 1, Theme.withAlpha(150));
			for (int i = 0; i < TABS.length; i++) {
				int ty = y + 6 + i * (ROW_H + 3);
				boolean sel = tab == i;
				boolean hov = in(lastMx, lastMy, x + 4, ty, side - 8, ROW_H);
				if (sel) {
					g.fill(x + 4, ty, x + side - 4, ty + ROW_H, Theme.withAlpha(48));
					g.fill(x + 4, ty, x + 6, ty + ROW_H, accent);
				} else if (hov) {
					g.fill(x + 4, ty, x + side - 4, ty + ROW_H, 0x22FFFFFF);
				}
				label(g, TABS[i].toUpperCase(Locale.ROOT), x + 11, ty + 4, side - 22, sel ? TEXT : DIM, hov, false);
				if (hov && leftClick) {
					selectTab(i);
					Sounds.click(true);
				}
			}
			cx = x + side + 7;
			cy = y + 6;
			cw = w - side - 13;
			ch = h - 12;
		} else {
			g.fill(x + 1, y + 1, x + w - 1, y + HEAD_H, HEAD_BG);
			g.fill(x + 1, y + HEAD_H - 1, x + w - 1, y + HEAD_H, Theme.withAlpha(150));
			int total = 0;
			for (String t : TABS) {
				total += tw(t.toUpperCase(Locale.ROOT)) + 14;
			}
			int tx = x + Math.max(4, (w - total) / 2);
			for (int i = 0; i < TABS.length; i++) {
				String name = TABS[i].toUpperCase(Locale.ROOT);
				int cwid = tw(name) + 14;
				boolean sel = tab == i;
				boolean hov = in(lastMx, lastMy, tx, y + 1, cwid, HEAD_H - 2);
				text(g, name, tx + 7, y + 6, sel ? TEXT : (hov ? 0xFFB8B8C2 : DIM));
				if (sel) {
					g.fill(tx + 4, y + HEAD_H - 3, tx + cwid - 4, y + HEAD_H - 1, accent);
				}
				if (hov && leftClick) {
					selectTab(i);
					Sounds.click(true);
				}
				tx += cwid;
			}
			cx = x + 8;
			cy = y + HEAD_H + 6;
			cw = w - 16;
			ch = h - HEAD_H - 12;
		}

		boolean searching = !search.trim().isEmpty();
		wScroll = clamp(wScroll, 0, Math.max(0, wContentH + 4 - ch));
		boolean hoverContent = in(lastMx, lastMy, cx, cy, cw, ch);
		g.enableScissor(cx, cy, cx + cw, cy + ch);
		int startY = cy - (int) wScroll;
		int endY = startY;
		if (!searching && tab == 6) {
			endY = drawThemes(g, cx, startY, Math.min(cw, 240), hoverContent, accent);
		} else {
			List<Module> mods;
			if (searching) {
				mods = allMatching();
			} else if (tab == 0) {
				mods = favModules();
			} else {
				mods = new ArrayList<>(ModuleManager.INSTANCE.in(Category.values()[tab - 1]));
			}
			if (mods.isEmpty()) {
				text(g, searching ? "NO MODULES FOUND" : "STAR A MODULE TO ADD IT HERE", cx + 4, startY + 4, DIM);
				endY = startY + 20;
			} else if (!spot && cw >= 300) {
				int colW = (cw - 8) / 2;
				int[] ys = {startY, startY};
				for (Module m : mods) {
					int c = ys[0] <= ys[1] ? 0 : 1;
					ys[c] = drawModule(g, m, cx + c * (colW + 8), ys[c], colW, hoverContent, accent);
				}
				endY = Math.max(ys[0], ys[1]);
			} else {
				int yy = startY;
				for (Module m : mods) {
					yy = drawModule(g, m, cx, yy, cw, hoverContent, accent);
				}
				endY = yy;
			}
		}
		wContentH = endY - startY + 2;
		g.disableScissor();
	}

	private void drawPanel(GuiGraphics g, Panel p, int accent) {
		List<Module> mods = p.favs ? favModules() : (p.category == null ? null : modulesFor(p.category));
		if (mods != null && mods.isEmpty() && !search.isEmpty()) {
			p.bodyH = 0;
			return; // hide panels with no search hits
		}
		boolean top = topPanel == p;
		int maxBody = Math.max(40, this.height - p.y - 14 - HEAD_H);
		p.bodyH = (int) Math.min(p.contentH + 4, maxBody);
		if (!p.open) {
			p.bodyH = 0;
		}
		int totalH = HEAD_H + p.bodyH;

		g.fill(p.x, p.y, p.x + pw, p.y + totalH, BG);
		outline(g, p.x, p.y, pw, totalH, Theme.withAlpha(90));
		g.fill(p.x + 1, p.y + 1, p.x + pw - 1, p.y + HEAD_H, HEAD_BG);
		g.fill(p.x + 1, p.y + HEAD_H - 1, p.x + pw - 1, p.y + HEAD_H, Theme.withAlpha(150));
		bold(g, p.title.toUpperCase(Locale.ROOT), p.x + 8, p.y + 6, TEXT);
		chevron(g, p.x + pw - 14, p.y + 7, p.open, DIM);

		if (top && in(lastMx, lastMy, p.x, p.y, pw, HEAD_H) && dragTarget == null) {
			if (leftClick) {
				// bring to front, start drag
				PANELS.remove(p);
				PANELS.add(p);
				dragPanel = p;
				dragMoved = false;
				dragStartX = lastMx;
				dragStartY = lastMy;
				dragOffX = lastMx - p.x;
				dragOffY = lastMy - p.y;
			}
			if (rightClick) {
				p.open = !p.open;
			}
		}
		if (!p.open) {
			return;
		}
		int bx = p.x + 1;
		int by = p.y + HEAD_H;
		int bw = pw - 2;
		p.scroll = clamp(p.scroll, 0, Math.max(0, p.contentH + 4 - p.bodyH));
		g.enableScissor(bx, by, bx + bw, by + p.bodyH);
		int y = by + 2 - (int) p.scroll;
		boolean hoverPanel = top && in(lastMx, lastMy, bx, by, bw, p.bodyH);
		int startY = y;
		if (p.category == null && !p.favs) {
			y = drawThemes(g, bx, y, bw, hoverPanel, accent);
		} else if (mods.isEmpty()) {
			text(g, "STAR A MODULE", bx + 8, y + 4, DIM);
			text(g, "TO ADD IT HERE", bx + 8, y + 15, DIM);
			y += 32;
		} else {
			for (Module m : mods) {
				y = drawModule(g, m, bx, y, bw, hoverPanel, accent);
			}
		}
		p.contentH = y - startY + 2;
		g.disableScissor();
	}

	// ------------------------------------------------------------------ modules

	private int drawModule(GuiGraphics g, Module m, int x, int y, int w, boolean hoverPanel, int accent) {
		boolean on = m.isEnabled();
		boolean open = EXPANDED.contains(m);
		boolean hover = hoverPanel && in(lastMx, lastMy, x, y, w, ROW_H);

		if (on) {
			g.fill(x, y, x + w, y + ROW_H, Theme.withAlpha(48));
			g.fill(x, y, x + 2, y + ROW_H, accent);
		} else if (hover) {
			g.fill(x, y, x + w, y + ROW_H, 0x22FFFFFF);
		}
		String key = m.getKey() == Module.NO_KEY ? "" : keyName(m.getKey());
		int keyW = key.isEmpty() ? 0 : tw(key) + 6;
		label(g, m.name.toUpperCase(Locale.ROOT), x + 7, y + 4, w - 36 - keyW - 7, on ? TEXT : DIM, hover, false);
		if (!key.isEmpty()) {
			text(g, key, x + w - 28 - tw(key), y + 4, DIM);
		}
		boolean fav = Theme.favourites.contains(m.name);
		boolean onStar = hover && lastMx >= x + w - 28 && lastMx < x + w - 18;
		star(g, x + w - 26, y + 4, fav ? 0xFFFF4545 : (onStar ? 0xBBB4B4C0 : 0x4D8A8A94));
		chevron(g, x + w - 12, y + 4, open, on ? accent : DIM);

		if (hover) {
			if (lastHover != m) {
				lastHover = m;
				Sounds.hover();
			}
			tooltip = m.description;
			boolean onArrow = lastMx >= x + w - 18;
			if (leftClick && dragPanel == null) {
				if (onArrow) {
					toggleOpen(m, open);
				} else if (onStar) {
					if (!Theme.favourites.remove(m.name)) {
						Theme.favourites.add(m.name);
					}
					Sounds.click(Theme.favourites.contains(m.name));
				} else {
					m.toggle();
					Sounds.click(m.isEnabled());
				}
			} else if (rightClick) {
				toggleOpen(m, open);
			}
		}
		y += ROW_H;

		// pinned settings are always shown
		int ph = 0;
		for (Setting<?> s : m.settings) {
			if (s.pinned) {
				ph += settingHeight(s);
			}
		}
		if (ph > 0) {
			g.fill(x + 3, y, x + w - 3, y + ph + 4, SUB_BG);
			y += 2;
			for (Setting<?> s : m.settings) {
				if (s.pinned) {
					y = drawSetting(g, s, x + 8, y, w - 16, hoverPanel, accent);
				}
			}
			y += 2;
		}

		if (open) {
			int sh = ROW_H;
			for (Setting<?> s : m.settings) {
				if (!s.pinned) {
					sh += settingHeight(s);
				}
			}
			g.fill(x + 3, y, x + w - 3, y + sh + 4, SUB_BG);
			y += 2;
			y = drawBindRow(g, m, x + 8, y, w - 16, hoverPanel);
			for (Setting<?> s : m.settings) {
				if (!s.pinned) {
					y = drawSetting(g, s, x + 8, y, w - 16, hoverPanel, accent);
				}
			}
			y += 2;
		}
		return y;
	}

	private static void toggleOpen(Module m, boolean open) {
		if (open) {
			EXPANDED.remove(m);
		} else {
			EXPANDED.add(m);
		}
	}

	private int drawBindRow(GuiGraphics g, Module m, int x, int y, int w, boolean hoverPanel) {
		boolean hover = hoverPanel && in(lastMx, lastMy, x, y, w, ROW_H);
		String label = binding == m ? "press key" : (m.getKey() == Module.NO_KEY ? "none" : keyName(m.getKey()));
		String v = "[" + label.toUpperCase(Locale.ROOT) + "]";
		int vw = Math.min(tw(v), (int) (w * 0.6));
		label(g, "KEYBIND", x, y + 4, w - vw - 8, DIM, hover, false);
		label(g, v, x + w - vw, y + 4, vw, binding == m ? Theme.argb() : (hover ? TEXT : DIM), hover, true);
		if (hover) {
			if (leftClick) {
				binding = m;
			} else if (rightClick) {
				m.setKey(Module.NO_KEY);
			}
		}
		return y + ROW_H;
	}

	private static int settingHeight(Setting<?> s) {
		if (s instanceof NumberSetting) {
			return 24;
		}
		if (s instanceof ColorSetting) {
			return 32;
		}
		return 15;
	}

	private int drawSetting(GuiGraphics g, Setting<?> s, int x, int y, int w, boolean hoverPanel, int accent) {
		int h = settingHeight(s);
		boolean hover = hoverPanel && in(lastMx, lastMy, x, y, w, h);
		String label = s.name.toUpperCase(Locale.ROOT);

		if (s instanceof BoolSetting b) {
			label(g, label, x, y + 3, w - 14, b.get() ? TEXT : DIM, hover, false);
			checkbox(g, x + w - 9, y + 2, b.get(), accent);
			if (hover && leftClick) {
				b.toggle();
				Sounds.click(b.get());
			}
		} else if (s instanceof ModeSetting ms) {
			String shown = "< " + ms.get().toUpperCase(Locale.ROOT) + " >";
			int vw = Math.min(tw(shown), (int) (w * 0.62));
			label(g, label, x, y + 3, w - vw - 6, DIM, hover, false);
			label(g, shown, x + w - vw, y + 3, vw, hover ? accent : TEXT, hover, true);
			if (hover && leftClick) {
				if (lastMx < x + w - vw / 2) {
					ms.prev();
				} else {
					ms.cycle();
				}
				Sounds.click(true);
			}
		} else if (s instanceof NumberSetting n) {
			String val = n.step >= 1 ? String.valueOf(n.intValue()) : String.format(Locale.ROOT, "%.2f", n.get());
			label(g, label, x, y + 2, w - tw(val) - 6, DIM, hover, false);
			text(g, val, x + w - tw(val), y + 2, TEXT);
			double frac = (n.get() - n.min) / (n.max - n.min);
			slider(g, x, y + 15, w, frac, accent);
			if (hover && leftClick && lastMy >= y + 9) {
				startDrag(n, 0, x, w);
			}
		} else if (s instanceof ColorSetting c) {
			label(g, label, x, y + 2, w - 22, DIM, hover, false);
			g.fill(x + w - 14, y + 2, x + w, y + 10, 0xFF000000 | c.get());
			outline(g, x + w - 14, y + 2, 14, 8, LINE);
			float[] hsb = c.hsb();
			int tw = (w - 8) / 2;
			int bx = x + tw + 8;
			hueBar(g, x, y + 16, tw, hsb[0]);
			valueBar(g, bx, y + 16, tw, hsb[2]);
			if (hover && leftClick && lastMy >= y + 12) {
				if (in(lastMx, lastMy, x - 2, y + 12, tw + 4, 18)) {
					startDrag(c, 0, x, tw);
				} else if (in(lastMx, lastMy, bx - 2, y + 12, tw + 4, 18)) {
					startDrag(c, 1, bx, tw);
				}
			}
		}
		return y + h;
	}

	private void slider(GuiGraphics g, int x, int ty, int w, double frac, int accent) {
		g.fill(x, ty, x + w, ty + 1, 0xFF3A3A44);
		g.fill(x, ty, x + (int) (w * frac), ty + 1, accent);
		int hx = x + (int) (w * frac);
		g.fill(hx - 1, ty - 3, hx + 1, ty + 4, TEXT);
	}

	private void hueBar(GuiGraphics g, int x, int ty, int tw, float hue) {
		for (int i = 0; i < tw; i += 2) {
			g.fill(x + i, ty, Math.min(x + i + 2, x + tw), ty + 6, Color.HSBtoRGB(i / (float) tw, 1f, 1f) | 0xFF000000);
		}
		int hx = x + (int) (hue * tw);
		g.fill(hx - 1, ty - 2, hx + 1, ty + 8, TEXT);
	}

	private void valueBar(GuiGraphics g, int x, int ty, int tw, float v) {
		for (int i = 0; i < tw; i += 2) {
			int c = (int) (255 * (i / (float) tw));
			g.fill(x + i, ty, Math.min(x + i + 2, x + tw), ty + 6, 0xFF000000 | (c << 16) | (c << 8) | c);
		}
		int vx = x + (int) (v * tw);
		g.fill(vx - 1, ty - 2, vx + 1, ty + 8, TEXT);
	}

	private void startDrag(Object target, int kind, int trackX, int trackW) {
		dragTarget = target;
		dragKind = kind;
		dragTrackX = trackX;
		dragTrackW = trackW;
		updateDrag(lastMx);
	}

	/** Marker objects for the Themes panel sliders. */
	private static final Object VOLUME = new Object();
	private static final Object CUSTOM_COLOR = new Object();

	private void updateDrag(int mx) {
		if (dragTrackW <= 0) {
			return;
		}
		double f = clamp((mx - dragTrackX) / (double) dragTrackW, 0, 1);
		if (dragTarget instanceof NumberSetting n) {
			n.set(n.min + f * (n.max - n.min));
		} else if (dragTarget instanceof ColorSetting c) {
			float[] hsb = c.hsb();
			if (dragKind == 0) {
				c.setHsb((float) f, hsb[1] == 0f ? 1f : hsb[1], hsb[2]);
			} else {
				c.setHsb(hsb[0], hsb[1], (float) Math.max(0.05, f));
			}
		} else if (dragTarget == VOLUME) {
			Theme.volume = f;
		} else if (dragTarget == CUSTOM_COLOR) {
			float[] hsb = Color.RGBtoHSB((Theme.custom >> 16) & 255, (Theme.custom >> 8) & 255, Theme.custom & 255, null);
			if (dragKind == 0) {
				Theme.custom = Color.HSBtoRGB((float) f, hsb[1] == 0f ? 0.8f : hsb[1], hsb[2]) & 0xFFFFFF;
			} else {
				Theme.custom = Color.HSBtoRGB(hsb[0], hsb[1], (float) Math.max(0.1, f)) & 0xFFFFFF;
			}
			Theme.mode = Theme.CUSTOM;
		}
	}

	// ------------------------------------------------------------------ themes panel

	private static final String[] LAYOUTS = {"Panels", "Tabs", "Spotlight"};
	private boolean layoutOpen;

	private int drawThemes(GuiGraphics g, int x, int y, int w, boolean hoverPanel, int accent) {
		// layout dropdown
		boolean lh = hoverPanel && in(lastMx, lastMy, x, y, w, ROW_H);
		if (lh) {
			g.fill(x, y, x + w, y + ROW_H, 0x22FFFFFF);
			if (leftClick && dragPanel == null) {
				layoutOpen = !layoutOpen;
				Sounds.click(true);
			}
		}
		text(g, "LAYOUT", x + 8, y + 4, DIM);
		String cur = LAYOUTS[Theme.layout].toUpperCase(Locale.ROOT);
		text(g, cur, x + w - 20 - tw(cur), y + 4, TEXT);
		chevron(g, x + w - 12, y + 4, layoutOpen, accent);
		y += ROW_H;
		if (layoutOpen) {
			g.fill(x + 3, y, x + w - 3, y + LAYOUTS.length * ROW_H + 4, SUB_BG);
			y += 2;
			for (int i = 0; i < LAYOUTS.length; i++) {
				boolean sel = Theme.layout == i;
				boolean oh = hoverPanel && in(lastMx, lastMy, x + 3, y, w - 6, ROW_H);
				if (sel) {
					g.fill(x + 3, y, x + w - 3, y + ROW_H, Theme.withAlpha(40));
					g.fill(x + 3, y, x + 5, y + ROW_H, accent);
				} else if (oh) {
					g.fill(x + 3, y, x + w - 3, y + ROW_H, 0x22FFFFFF);
				}
				text(g, LAYOUTS[i].toUpperCase(Locale.ROOT), x + 12, y + 4, sel ? TEXT : DIM);
				if (oh && leftClick && dragPanel == null) {
					Theme.layout = i;
					layoutOpen = false;
					wScroll = 0;
					Sounds.click(true);
				}
				y += ROW_H;
			}
			y += 2;
		}
		y += 4;
		for (int i = 0; i < Theme.PRESETS.length; i++) {
			y = themeRow(g, x, y, w, hoverPanel, Theme.PRESETS[i].name().toUpperCase(Locale.ROOT),
				0xFF000000 | Theme.PRESETS[i].rgb(), Theme.mode == i, i);
		}
		y = themeRow(g, x, y, w, hoverPanel, "RAINBOW", Theme.argb(), Theme.mode == Theme.RAINBOW, Theme.RAINBOW);
		y = themeRow(g, x, y, w, hoverPanel, "+ ADD CUSTOM", 0xFF000000 | Theme.custom, Theme.mode == Theme.CUSTOM, Theme.CUSTOM);

		if (Theme.mode == Theme.CUSTOM) {
			g.fill(x + 3, y, x + w - 3, y + 24, SUB_BG);
			int tw = (w - 24) / 2;
			float[] hsb = Color.RGBtoHSB((Theme.custom >> 16) & 255, (Theme.custom >> 8) & 255, Theme.custom & 255, null);
			int hx = x + 8;
			int vx = hx + tw + 8;
			hueBar(g, hx, y + 9, tw, hsb[0]);
			valueBar(g, vx, y + 9, tw, hsb[2]);
			if (hoverPanel && leftClick) {
				if (in(lastMx, lastMy, hx - 2, y + 4, tw + 4, 16)) {
					startDrag(CUSTOM_COLOR, 0, hx, tw);
				} else if (in(lastMx, lastMy, vx - 2, y + 4, tw + 4, 16)) {
					startDrag(CUSTOM_COLOR, 1, vx, tw);
				}
			}
			y += 26;
		}

		y += 4;
		bold(g, "SOUNDS", x + 8, y + 2, DIM);
		y += 14;

		// master volume
		int vw = w - 16;
		String pct = Math.round(Theme.volume * 100) + "%";
		label(g, "MASTER VOLUME", x + 8, y + 2, w - 24 - tw(pct), TEXT, hoverPanel && in(lastMx, lastMy, x, y, w, 12), false);
		text(g, pct, x + w - 8 - tw(pct), y + 2, accent);
		slider(g, x + 8, y + 17, vw, Theme.volume, accent);
		if (hoverPanel && leftClick && in(lastMx, lastMy, x + 8, y + 10, vw, 14)) {
			startDrag(VOLUME, 0, x + 8, vw);
		}
		y += 26;

		y = soundRow(g, x, y, w, hoverPanel, "GUI OPEN/CLOSE", 0, accent);
		y = soundRow(g, x, y, w, hoverPanel, "HOVER", 1, accent);
		y = soundRow(g, x, y, w, hoverPanel, "CLICKS & TOGGLES", 2, accent);
		y = soundRow(g, x, y, w, hoverPanel, "NOTIFICATIONS", 3, accent);
		return y + 2;
	}

	private int themeRow(GuiGraphics g, int x, int y, int w, boolean hoverPanel, String name, int dot, boolean selected, int mode) {
		boolean hover = hoverPanel && in(lastMx, lastMy, x, y, w, ROW_H);
		if (selected) {
			g.fill(x, y, x + w, y + ROW_H, Theme.withAlpha(40));
			g.fill(x, y, x + 2, y + ROW_H, Theme.argb());
		} else if (hover) {
			g.fill(x, y, x + w, y + ROW_H, 0x22FFFFFF);
		}
		g.fill(x + 8, y + 4, x + 15, y + 11, dot);
		label(g, name, x + 22, y + 4, w - 28, selected ? TEXT : DIM, hover, false);
		if (hover && leftClick && dragPanel == null) {
			Theme.mode = mode;
			Sounds.click(true);
		}
		return y + ROW_H;
	}

	private int soundRow(GuiGraphics g, int x, int y, int w, boolean hoverPanel, String name, int which, int accent) {
		boolean on = switch (which) {
			case 0 -> Theme.soundOpen;
			case 1 -> Theme.soundHover;
			case 2 -> Theme.soundClick;
			default -> Theme.soundNotify;
		};
		boolean hover = hoverPanel && in(lastMx, lastMy, x, y, w, ROW_H);
		label(g, name, x + 8, y + 4, w - 34, on ? TEXT : DIM, hover, false);
		checkbox(g, x + w - 17, y + 3, on, accent);
		if (hover && leftClick && dragPanel == null) {
			boolean v = !on;
			switch (which) {
				case 0 -> Theme.soundOpen = v;
				case 1 -> Theme.soundHover = v;
				case 2 -> Theme.soundClick = v;
				default -> Theme.soundNotify = v;
			}
			Sounds.click(v);
		}
		return y + ROW_H;
	}

	// ------------------------------------------------------------------ key names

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
				yield "K" + key;
			}
		};
	}
}
