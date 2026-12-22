package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/**
 * The pixel buddy. Each character is one pixel wide and two pixels tall:
 * '#' body, 'o' eye, '.' empty.
 */
public final class Buddy {
	public static final int WIDTH = 18;
	public static final int HEIGHT = 10;

	private static final String[] BODY = {
			"...############...",
			"...##o######o##...",
			".################.",
			"...############...",
	};
	private static final String LEGS = "....#.#....#.#....";
	private static final String LEGS_STEP = "...#.#......#.#...";

	private Buddy() {
	}

	/** Draws the buddy with its top-left corner at (x, y), each pixel being {@code scale} GUI pixels. */
	public static void draw(GuiGraphicsExtractor g, int x, int y, int scale, boolean walking) {
		long time = Modules.ANIMATE.value ? Util.getMillis() : 1000;
		boolean blink = time % 4000 < 150;
		boolean step = walking && time / 200 % 2 == 0;
		int bob = Modules.ANIMATE.value && !walking && time / 600 % 2 == 0 ? scale : 0;

		// The body dips by one pixel while the feet stay on the ground.
		for (int row = 0; row < BODY.length; row++) {
			row(g, BODY[row], x, y + row * 2 * scale + bob, scale, 2 * scale, blink);
		}

		row(g, step ? LEGS_STEP : LEGS, x, y + 8 * scale + bob, scale, 2 * scale - bob, blink);
	}

	private static void row(GuiGraphicsExtractor g, String cells, int x, int y, int scale, int height, boolean blink) {
		int start = 0;

		// Merge runs of the same cell so a row is only a few rectangles.
		for (int i = 1; i <= cells.length(); i++) {
			if (i < cells.length() && cells.charAt(i) == cells.charAt(start)) continue;

			char cell = cells.charAt(start);

			if (cell != '.') {
				int color = cell == 'o' && !blink ? Theme.INK : Theme.ACCENT;
				g.fill(x + start * scale, y, x + i * scale, y + height, color);
			}

			start = i;
		}
	}
}
