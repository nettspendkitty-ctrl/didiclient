package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The palette (terracotta, cream, warm charcoal) and the shapes shared by every screen. */
public final class Theme {
	public static final int ACCENT = 0xFFD97757;
	public static final int ACCENT_DARK = 0xFFB85C3E;
	public static final int CREAM = 0xFFFAF9F5;
	public static final int INK = 0xFF1F1E1D;

	private Theme() {
	}

	private static int pick(int dark, int light) {
		return Modules.LIGHT.value ? light : dark;
	}

	public static int background() {
		return pick(0xFF262624, 0xFFFAF9F5);
	}

	public static int sidebar() {
		return pick(0xFF1F1E1D, 0xFFF0EEE6);
	}

	public static int card() {
		return pick(0xFF30302E, 0xFFF0EEE6);
	}

	public static int cardHover() {
		return pick(0xFF3B3A37, 0xFFE8E6DC);
	}

	public static int track() {
		return pick(0xFF55534E, 0xFFC9C6BA);
	}

	public static int text() {
		return pick(CREAM, INK);
	}

	public static int muted() {
		return pick(0xFFB0AEA5, 0xFF6B6963);
	}

	public static int withAlpha(int color, float alpha) {
		return Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24 | color & 0xFFFFFF;
	}

	/** A filled box with its corner pixels cut off, for a soft pixel-art look. */
	public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
		g.fill(x + 1, y, x + w - 1, y + 1, color);
		g.fill(x, y + 1, x + w, y + h - 1, color);
		g.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
	}

	public static void text(GuiGraphicsExtractor g, String text, int x, int y, int color) {
		g.text(Minecraft.getInstance().font, text, x, y, color, false);
	}

	public static void centered(GuiGraphicsExtractor g, String text, int centerX, int y, int color) {
		text(g, text, centerX - width(text) / 2, y, color);
	}

	public static int width(String text) {
		return Minecraft.getInstance().font.width(text);
	}

	public static void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		box(g, x, y, 20, 10, on ? ACCENT : track());
		box(g, on ? x + 11 : x + 1, y + 1, 8, 8, CREAM);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}
}
