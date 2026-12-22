package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.Window;
import dev.didiclient.client.module.Modules;
import net.minecraft.client.Minecraft;

/**
 * Picks how big our screens are drawn. Sizes are whole numbers of real pixels wherever possible,
 * so the pixel art and text stay sharp in any window and with any GUI Scale.
 */
public final class Scale {
	private Scale() {
	}

	/** The factor from our layout units to Minecraft's GUI units, for a layout that needs w by h units. */
	public static float fit(int w, int h, int percent) {
		Window window = Minecraft.getInstance().getWindow();
		float guiScale = window.getGuiScale();
		float largest = Math.min(window.getWidth() / (float) w, window.getHeight() / (float) h);
		// In a window too small for one pixel per unit, shrink below that rather than run off the edge.
		if (largest < 1) return largest / guiScale;

		float wanted = Modules.AUTO_SCALE.enabled() ? Math.round(largest * percent / 100f) : guiScale;
		return Math.clamp(wanted, 1, (int) largest) / guiScale;
	}

	/** The nearest whole real pixel, for things that should glide without going blurry. */
	static float snap(float position) {
		float guiScale = Minecraft.getInstance().getWindow().getGuiScale();
		return Math.round(position * guiScale) / guiScale;
	}

	/** The scale for free-floating things such as the click buddies. */
	public static float unit() {
		return fit(MenuScreen.WIDTH, MenuScreen.HEIGHT, 75);
	}
}
