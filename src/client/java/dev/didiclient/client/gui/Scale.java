package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

/**
 * Picks how big our screens are drawn. Sizes are whole numbers of real pixels wherever possible,
 * so the pixel art and text stay sharp in any window and with any GUI Scale.
 */
public final class Scale {
	private Scale() {
	}

	/** How much of the window a menu fills when it picks its own size. */
	private static final float AUTO = 0.75f;

	private static float largest(int w, int h) {
		Window window = Minecraft.getInstance().getWindow();
		return Math.min(window.getWidth() / (float) w, window.getHeight() / (float) h);
	}

	/** The biggest size from 1 to 4 that fits the window. */
	public static int limit(int w, int h) {
		return Math.clamp((int) largest(w, h), 1, 4);
	}

	/**
	 * The factor from our layout units to Minecraft's GUI units, for a layout that needs w by h units. Sizes work like
	 * Minecraft's GUI Scale: real pixels per unit, or 0 to suit the window.
	 */
	public static float fit(int w, int h, int size) {
		float guiScale = Minecraft.getInstance().getWindow().getGuiScale();
		float largest = largest(w, h);
		// In a window too small for one pixel per unit, shrink below that rather than run off the edge.
		if (largest < 1) return largest / guiScale;

		float wanted = size == 0 ? Math.round(largest * AUTO) : size;
		return Math.clamp(wanted, 1, (int) largest) / guiScale;
	}

	/** The nearest whole real pixel, for things that should glide without going blurry. */
	static float snap(float position) {
		float guiScale = Minecraft.getInstance().getWindow().getGuiScale();
		return Math.round(position * guiScale) / guiScale;
	}

	/** The scale for free-floating things such as the click buddies. */
	public static float unit() {
		return fit(MenuScreen.MIN_WIDTH, MenuScreen.MIN_HEIGHT, 0);
	}
}
