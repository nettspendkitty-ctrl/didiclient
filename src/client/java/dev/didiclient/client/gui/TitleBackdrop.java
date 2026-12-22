package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** A warm dusk sky with drifting pixel stars and a blocky horizon. */
public final class TitleBackdrop {
	private TitleBackdrop() {
	}

	public static void draw(GuiGraphicsExtractor g, int width, int height) {
		boolean light = Modules.LIGHT.value;
		g.fillGradient(0, 0, width, height, light ? 0xFFFAF9F5 : 0xFF1F1E1D, light ? 0xFFF2D5C4 : 0xFF5A3426);
		long time = Modules.ANIMATE.value ? Util.getMillis() : 0;

		for (int i = 0; i < 60; i++) {
			// Fixed pseudo-random spots, so the stars do not jump about between frames.
			int hash = i * 0x9E3779B1;
			int x = Math.floorMod((hash >>> 8) + (int) (time / (60 + i % 5 * 30)), width);
			int y = Math.floorMod(hash >>> 3, Math.max(1, height * 2 / 3));
			float twinkle = 0.35f + 0.25f * (float) Math.sin(time / 700.0 + i);
			int size = i % 7 == 0 ? 2 : 1;
			g.fill(x, y, x + size, y + size, Theme.withAlpha(light ? Theme.ACCENT : Theme.CREAM, twinkle));
		}

		hills(g, width, height, 34, 0.021, light ? 0xFFE5AE94 : 0xFF7A432F);
		hills(g, width, height, 18, 0.034, light ? 0xFFD97757 : 0xFF3A2219);
	}

	private static void hills(GuiGraphicsExtractor g, int width, int height, int base, double frequency, int color) {
		for (int x = 0; x < width; x += 8) {
			int hill = base + (int) Math.round(Math.sin(x * frequency) * 2 + Math.sin(x * frequency * 0.37 + 1) * 2) * 4;
			g.fill(x, height - hill, x + 8, height, color);
		}
	}
}
