package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** A warm dusk sky with drifting pixel stars and a blocky horizon. */
public final class TitleBackdrop {
	private TitleBackdrop() {
	}

	/** Fills a screen of this many GUI units, at the title screen's scale. */
	public static void draw(GuiGraphicsExtractor g, int screenWidth, int screenHeight) {
		draw(g, screenWidth, screenHeight, Theme.creamAmount());
	}

	/** The night version whatever the mode, for menus with white text. */
	public static void drawDark(GuiGraphicsExtractor g, int screenWidth, int screenHeight) {
		draw(g, screenWidth, screenHeight, 0);
	}

	private static void draw(GuiGraphicsExtractor g, int screenWidth, int screenHeight, float cream) {
		float scale = DidiTitleScreen.scale();
		g.pose().pushMatrix();
		g.pose().scale(scale);
		drawScaled(g, (int) Math.ceil(screenWidth / scale), (int) Math.ceil(screenHeight / scale), cream);
		g.pose().popMatrix();
	}

	private static void drawScaled(GuiGraphicsExtractor g, int width, int height, float cream) {
		g.fillGradient(0, 0, width, height, Theme.mix(0xFF1F1E1D, 0xFFFAF9F5, cream), Theme.mix(0xFF5A3426, 0xFFF2D5C4, cream));
		long time = Modules.ANIMATIONS.enabled() ? Util.getMillis() : 0;

		for (int i = 0; i < 60; i++) {
			// Fixed pseudo-random spots, so the stars do not jump about between frames.
			int hash = i * 0x9E3779B1;
			int x = Math.floorMod((hash >>> 8) + (int) (time / (60 + i % 5 * 30)), width);
			int y = Math.floorMod(hash >>> 3, Math.max(1, height * 2 / 3));
			float twinkle = 0.35f + 0.25f * (float) Math.sin(time / 700.0 + i);
			int size = i % 7 == 0 ? 2 : 1;
			g.fill(x, y, x + size, y + size, Theme.withAlpha(Theme.mix(Theme.CREAM, Theme.ACCENT, cream), twinkle));
		}

		hills(g, width, height, 34, 0.021, Theme.mix(0xFF7A432F, 0xFFE5AE94, cream));
		walker(g, width, height, 34, 0.021, time, 14, 0);
		walker(g, width, height, 34, 0.021, time, 9, 0.55f);
		hills(g, width, height, 18, 0.034, Theme.mix(0xFF3A2219, 0xFFC4623F, cream));
	}

	private static int hill(int x, int base, double frequency) {
		return base + (int) Math.round(Math.sin(x * frequency) * 2 + Math.sin(x * frequency * 0.37 + 1) * 2) * 4;
	}

	private static void hills(GuiGraphicsExtractor g, int width, int height, int base, double frequency, int color) {
		int start = 0;

		// Steps of the same height are one rectangle.
		for (int x = 8; start < width; x += 8) {
			int hill = hill(start, base, frequency);
			if (x < width && hill(x, base, frequency) == hill) continue;
			g.fill(start, height - hill, x, height, color);
			start = x;
		}
	}

	/** A buddy strolling along the hills, hopping from step to step. */
	private static void walker(GuiGraphicsExtractor g, int width, int height, int base, double frequency, long time, int speed, float offset) {
		int x = (int) ((time * speed / 1000f + offset * width) % (width + Buddy.WIDTH * 2)) - Buddy.WIDTH;
		int ground = 0;

		for (int foot = Math.floorDiv(x + 4, 8) * 8; foot < x + 14; foot += 8) {
			ground = Math.max(ground, hill(foot, base, frequency));
		}

		Buddy.draw(g, x, height - ground - Buddy.HEIGHT, 1, true);
	}
}
