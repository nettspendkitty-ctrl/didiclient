package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

/**
 * The colours and the shapes shared by every screen. Colours are written down as they look in the Claude theme
 * (terracotta, cream, warm charcoal), and {@link #tone} turns them into those of the theme that was picked.
 */
public final class Theme {
	/** As designed. To draw with it, use {@link #accent}. */
	static final int ACCENT = 0xFFD97757;
	static final int ACCENT_LIGHT = 0xFFEB9A7C;
	public static final int CREAM = 0xFFFAF9F5;
	public static final int INK = 0xFF1F1E1D;

	/** In layout units, and units per millisecond. */
	private static final int WAVE_GAP = 280;
	private static final int WAVE_LENGTH = 34;
	private static final float WAVE_SPEED = 0.09f;

	/** How far each corner row is cut in, by corner radius. */
	private static final int[][] CORNERS = {{}, {1}, {2, 1}, {3, 1, 1}, {4, 2, 1, 1}};
	private static final Anim CREAM_MODE = new Anim(0);
	/** For the render thread. Painting in the background goes through a palette of its own. */
	private static final Int2IntOpenHashMap TONES = new Int2IntOpenHashMap();
	private static Palette palette = Palette.of(ACCENT);
	private static int accent = ACCENT;
	private static int accentLight = ACCENT_LIGHT;
	/** When the theme changed, or 0 once the inventory pictures are being repainted for it. */
	private static long repainted;
	/** Measured once per frame, or 0 when that still has to happen. */
	private static float fontSize;

	private Theme() {
	}

	public static int accent() {
		return accent;
	}

	public static int accentLight() {
		return accentLight;
	}

	static Palette palette() {
		return palette;
	}

	/** A colour from the Claude theme in the theme that was picked. */
	public static int tone(int color) {
		return TONES.computeIfAbsent(color, palette::tone);
	}

	private static void updatePalette() {
		Palette wanted = Modules.palette();

		if (!wanted.equals(palette)) {
			palette = wanted;
			TONES.clear();
			accent = palette.tone(ACCENT);
			accentLight = palette.tone(ACCENT_LIGHT);
			Art.repaint();
			BuddyCursor.update();
			repainted = Util.getMillis();
		} else if (repainted != 0 && Util.getMillis() - repainted > 400) {
			// Not while a colour slider is still moving.
			repainted = 0;
			InventorySkin.prepare();
		}
	}

	/** Switching cream mode fades every colour across. */
	public static int pick(int dark, int light) {
		return mix(tone(dark), tone(light), creamAmount());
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

	/** How far a row this far from the top or bottom is cut in. */
	static int inset(int row, int radius) {
		return row < CORNERS[radius].length ? CORNERS[radius][row] : 0;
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

	/** Below 1 for a texture pack font that is taller than a line of our layout, to bring it back to normal size. */
	private static float fontSize() {
		if (fontSize == 0) fontSize = measureFont();
		return fontSize;
	}

	/** The font and the theme may have changed since the last frame. */
	public static void newFrame() {
		fontSize = 0;
		updatePalette();
	}

	private static float measureFont() {
		var bounds = Minecraft.getInstance().font.prepareText("Hg", 0, 0, -1, false, 0).bounds();
		return bounds == null ? 1 : Math.min(1, 11f / Math.max(1, bounds.height()));
	}

	static boolean textMoves() {
		return Modules.ANIMATED_TEXT.enabled() && Modules.ANIMATIONS.enabled();
	}

	/** Text that stays still, for whoever moves it around themselves. */
	public static void text(GuiGraphicsExtractor g, String text, int x, int y, int color) {
		scaledText(g, text, x, y, 1, color, false);
	}

	private static void scaledText(GuiGraphicsExtractor g, String text, int x, int y, float squeeze, int color, boolean waving) {
		float size = fontSize();
		float scale = size * squeeze;

		if (scale == 1 && !waving) {
			g.text(Minecraft.getInstance().font, text, x, y, color, false);
			return;
		}

		g.pose().pushMatrix();
		// Letters stand on a line 7 below y. Squeezed text moves up a little to stay centred with its neighbours.
		g.pose().translate(x, y + 7 * (1 - size) + 3.5f * size * (1 - squeeze));
		g.pose().scale(scale);
		if (waving) wave(g, text, x + y * 0.6f, color);
		else g.text(Minecraft.getInstance().font, text, 0, 0, color, false);
		g.pose().popMatrix();
	}

	/**
	 * A wave rolls across the screen, and letters hop and light up while it passes. The rest of the text is drawn
	 * in one go, because every separate letter costs time.
	 */
	private static void wave(GuiGraphicsExtractor g, String text, float start, int color) {
		var font = Minecraft.getInstance().font;
		float crest = Util.getMillis() % 1_000_000_000L * WAVE_SPEED % WAVE_GAP;
		float first = Math.floorMod((int) (crest - start), WAVE_GAP);

		// The wave is somewhere else right now.
		if (first - WAVE_LENGTH > font.width(text)) {
			g.text(font, text, 0, 0, color, false);
			return;
		}

		// Hops are whole real pixels, so the letters stay sharp.
		float pixel = 1 / Math.max(0.01f, g.pose().m11() * Minecraft.getInstance().getWindow().getGuiScale());
		int resting = 0;

		for (int i = 0; i < text.length(); ) {
			int next = text.offsetByCodePoints(i, 1);
			float behind = first - font.width(text.substring(0, i));

			if (behind > 0 && behind < WAVE_LENGTH) {
				if (resting < i) g.text(font, text.substring(resting, i), font.width(text.substring(0, resting)), 0, color, false);
				float height = (float) Math.sin(behind / WAVE_LENGTH * Math.PI);
				// Dark text is on a bright button or on cream, where a lighter colour would be hard to read.
				int lit = brightness(color) < 90 ? color : mix(color, accentLight, height);
				g.pose().pushMatrix();
				g.pose().translate(font.width(text.substring(0, i)), -Math.round(height * 2 / pixel) * pixel);
				g.text(font, text.substring(i, next), 0, 0, lit, false);
				g.pose().popMatrix();
				resting = next;
			}

			i = next;
		}

		if (resting < text.length()) g.text(font, text.substring(resting), font.width(text.substring(0, resting)), 0, color, false);
	}

	private static int brightness(int color) {
		return ((color >> 16 & 0xFF) * 3 + (color >> 8 & 0xFF) * 6 + (color & 0xFF)) / 10;
	}

	/** Text that shrinks if it has to. Fonts from texture packs can be much wider than Minecraft's own. */
	public static void fitted(GuiGraphicsExtractor g, String text, int x, int y, int maxWidth, int color) {
		int width = width(text);
		scaledText(g, text, x, y, width <= maxWidth ? 1 : maxWidth / (float) width, color,
				textMoves());
	}

	public static void centered(GuiGraphicsExtractor g, String text, int centerX, int y, int maxWidth, int color) {
		fitted(g, text, centerX - Math.min(width(text), maxWidth) / 2, y, maxWidth, color);
	}

	public static int width(String text) {
		return (int) Math.ceil(Minecraft.getInstance().font.width(text) * fontSize());
	}

	/** A switch whose knob is {@code on} (0 to 1) of the way across. */
	public static void toggle(GuiGraphicsExtractor g, int x, int y, float on) {
		box(g, x, y, 22, 12, 3, mix(track(), accent, on));
		box(g, x + 2 + Math.round(on * 10), y + 2, 8, 8, 2, CREAM);
	}

	public static boolean inside(double mx, double my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static void clickSound() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
	}
}
