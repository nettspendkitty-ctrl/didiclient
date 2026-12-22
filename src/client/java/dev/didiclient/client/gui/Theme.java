package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** The palette (terracotta, cream, warm charcoal) and the shapes shared by every screen. */
public final class Theme {
	public static final int ACCENT = 0xFFD97757;
	public static final int ACCENT_LIGHT = 0xFFEB9A7C;
	public static final int CREAM = 0xFFFAF9F5;
	public static final int INK = 0xFF1F1E1D;

	/** How far each corner row is cut in, by corner radius. */
	private static final int[][] CORNERS = {{}, {1}, {2, 1}, {3, 1, 1}, {4, 2, 1, 1}};
	private static final Anim CREAM_MODE = new Anim(0);

	private Theme() {
	}

	/** Switching cream mode fades every colour across. */
	public static int pick(int dark, int light) {
		return mix(dark, light, creamAmount());
	}

	/** From 0 (dark) to 1 (cream). */
	public static float creamAmount() {
		return CREAM_MODE.to(Modules.CREAM_MODE.enabled(), 8);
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
		return pick(0xFF3F3D39, 0xFFE3E0D3);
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

	public static int mix(int from, int to, float amount) {
		int result = 0;

		for (int shift = 0; shift < 32; shift += 8) {
			int a = from >>> shift & 0xFF;
			int b = to >>> shift & 0xFF;
			result |= Math.round(a + (b - a) * Math.clamp(amount, 0f, 1f)) << shift;
		}

		return result;
	}

	/** A filled box with pixel-rounded corners, radius 0 to 4. */
	public static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
		int[] insets = CORNERS[radius];

		for (int row = 0; row < insets.length; row++) {
			g.fill(x + insets[row], y + row, x + w - insets[row], y + row + 1, color);
			g.fill(x + insets[row], y + h - row - 1, x + w - insets[row], y + h - row, color);
		}

		g.fill(x, y + insets.length, x + w, y + h - insets.length, color);
	}

	/** A soft shadow around where a box of this size will be drawn. */
	public static void shadow(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		for (int i = 5; i > 0; i--) {
			box(g, x - i, y - i + 3, w + i * 2, h + i * 2, 4, 0x16000000);
		}
	}

	public static void text(GuiGraphicsExtractor g, String text, int x, int y, int color) {
		g.text(Minecraft.getInstance().font, styled(text), x, y, color, false);
	}

	public static void centered(GuiGraphicsExtractor g, String text, int centerX, int y, int color) {
		text(g, text, centerX - width(text) / 2, y, color);
	}

	private static Component styled(String text) {
		return Component.literal(text).withStyle(style -> style.withFont(Fonts.current()));
	}

	public static int width(String text) {
		return Minecraft.getInstance().font.width(styled(text));
	}

	/** A switch whose knob is {@code on} (0 to 1) of the way across. */
	public static void toggle(GuiGraphicsExtractor g, int x, int y, float on) {
		box(g, x, y, 22, 12, 3, mix(track(), ACCENT, on));
		box(g, x + 2 + Math.round(on * 10), y + 2, 8, 8, 2, CREAM);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static void clickSound() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
	}
}
