package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** A small piece of the title screen's sky and hills, for the backs of panels. */
final class Dusk {
	private Dusk() {
	}

	static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, float alpha) {
		g.fillGradient(x, y, x + w, y + h, Theme.withAlpha(Theme.pick(0x211F1E, 0xFAF9F5), alpha),
				Theme.withAlpha(Theme.pick(0x5A3426, 0xF2D5C4), alpha));
		long time = Modules.ANIMATIONS.enabled() ? Util.getMillis() : 0;
		int star = Theme.pick(Theme.CREAM, Theme.ACCENT);

		for (int i = 0; i < w * h / 900; i++) {
			int hash = (i + 1) * 0x9E3779B1;
			int starX = x + Math.floorMod(hash >>> 8, w);
			int starY = y + Math.floorMod(hash >>> 3, Math.max(1, h * 3 / 4));
			float twinkle = 0.4f + 0.3f * (float) Math.sin(time / 600.0 + i * 1.7);
			g.fill(starX, starY, starX + 1, starY + 1, Theme.withAlpha(star, twinkle * alpha));
		}

		hills(g, x, y, w, h, h / 4, 0.045, Theme.withAlpha(Theme.pick(0x7A432F, 0xEBC0AB), alpha));
		hills(g, x, y, w, h, h / 8, 0.07, Theme.withAlpha(Theme.pick(0x3A2219, 0xE5AE94), alpha));
	}

	private static void hills(GuiGraphicsExtractor g, int x, int y, int w, int h, int base, double frequency, int color) {
		int step = Math.max(1, h / 60);

		for (int column = 0; column < w; column += 4) {
			double wave = Math.sin(column * frequency) + Math.sin(column * frequency * 0.37 + 1);
			int height = Math.clamp(base + Math.round((float) wave * base / 6f / step) * step, 1, h);
			g.fill(x + column, y + h - height, x + Math.min(w, column + 4), y + h, color);
		}
	}
}
