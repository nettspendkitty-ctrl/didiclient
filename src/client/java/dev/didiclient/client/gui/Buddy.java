package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Util;

/** The pixel buddy. Each character is one pixel wide and two pixels tall. */
public final class Buddy {
	public static final int WIDTH = 18;
	public static final int HEIGHT = 10;
	public static final int LEFT_EYE = 5;
	public static final int RIGHT_EYE = 12;

	static final String[] BODY = {
			"...############...",
			"...############...",
			".################.",
			"...############...",
	};
	static final String LEGS = "....#.#....#.#....";
	private static final String LEGS_STEP = "...#.#......#.#...";

	private Buddy() {
	}

	/** Draws the buddy with its top-left corner at (x, y), each pixel being {@code scale} GUI pixels. */
	public static void draw(GuiGraphicsExtractor g, int x, int y, int scale, boolean walking) {
		draw(g, x, y, scale, walking, Theme.ACCENT, 0, 0);
	}

	/** Draws the buddy with its eyes turned towards the mouse. */
	public static void drawWatching(GuiGraphicsExtractor g, int x, int y, int scale, int mouseX, int mouseY) {
		double dx = mouseX - (x + WIDTH * scale / 2.0);
		double dy = mouseY - (y + 3.0 * scale);
		double length = Math.max(20, Math.hypot(dx, dy));
		draw(g, x, y, scale, false, Theme.ACCENT, (int) Math.round(dx / length * scale), (int) Math.round(dy / length * scale));
	}

	private static void draw(GuiGraphicsExtractor g, int x, int y, int scale, boolean walking, int color, int lookX, int lookY) {
		long time = Modules.ANIMATIONS.enabled() ? Util.getMillis() : 1000;
		boolean blink = time % 4000 < 150;
		boolean step = walking && time / 200 % 2 == 0;
		// The body dips while the feet stay on the ground.
		int bob = !walking && time / 600 % 2 == 0 ? scale : 0;

		for (int row = 0; row < BODY.length; row++) {
			row(g, BODY[row], x, y + row * 2 * scale + bob, scale, 2 * scale, color);
		}

		row(g, step ? LEGS_STEP : LEGS, x, y + 8 * scale + bob, scale, 2 * scale - bob, color);

		if (!blink) {
			int eyeY = y + 2 * scale + bob + lookY;
			g.fill(x + LEFT_EYE * scale + lookX, eyeY, x + (LEFT_EYE + 1) * scale + lookX, eyeY + 2 * scale, Theme.INK);
			g.fill(x + RIGHT_EYE * scale + lookX, eyeY, x + (RIGHT_EYE + 1) * scale + lookX, eyeY + 2 * scale, Theme.INK);
		}
	}

	/** A small still buddy centred on the current origin, for spinning and scaling with the pose. */
	static void drawCentered(GuiGraphicsExtractor g, int color) {
		int x = -WIDTH / 2;
		int y = -HEIGHT / 2;
		g.fill(x + 3, y, x + 15, y + 8, color);
		g.fill(x + 1, y + 4, x + 3, y + 6, color);
		g.fill(x + 15, y + 4, x + 17, y + 6, color);
		row(g, LEGS, x, y + 8, 1, 2, color);
		g.fill(x + LEFT_EYE, y + 2, x + LEFT_EYE + 1, y + 4, Theme.INK);
		g.fill(x + RIGHT_EYE, y + 2, x + RIGHT_EYE + 1, y + 4, Theme.INK);
	}

	private static void row(GuiGraphicsExtractor g, String cells, int x, int y, int scale, int height, int color) {
		int start = 0;

		// Merge runs of the same cell so a row is only a few rectangles.
		for (int i = 1; i <= cells.length(); i++) {
			if (i < cells.length() && cells.charAt(i) == cells.charAt(start)) continue;
			if (cells.charAt(start) == '#') g.fill(x + start * scale, y, x + i * scale, y + height, color);
			start = i;
		}
	}
}
