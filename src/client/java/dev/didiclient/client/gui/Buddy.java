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

	/** Standing, dipping down and stepping. */
	private static Art.Sprite[] bodies;
	private static Art.Sprite small;

	private Buddy() {
	}

	/** Draws the buddy with its top-left corner at (x, y), each pixel being {@code scale} GUI pixels. */
	public static void draw(GuiGraphicsExtractor g, int x, int y, int scale, boolean walking) {
		draw(g, x, y, scale, walking, Theme.accent(), 0, 0);
	}

	/** Draws the buddy with its eyes turned towards the mouse. */
	public static void drawWatching(GuiGraphicsExtractor g, int x, int y, int scale, int mouseX, int mouseY) {
		double dx = mouseX - (x + WIDTH * scale / 2.0);
		double dy = mouseY - (y + 3.0 * scale);
		double length = Math.max(20, Math.hypot(dx, dy));
		draw(g, x, y, scale, false, Theme.accent(), (int) Math.round(dx / length * scale), (int) Math.round(dy / length * scale));
	}

	private static void draw(GuiGraphicsExtractor g, int x, int y, int scale, boolean walking, int color, int lookX, int lookY) {
		long time = Modules.ANIMATIONS.enabled() ? Util.getMillis() : 1000;
		boolean blink = time % 4000 < 150;
		boolean step = walking && time / 200 % 2 == 0;
		// The body dips while the feet stay on the ground.
		int bob = !walking && time / 600 % 2 == 0 ? scale : 0;

		if (bodies == null) bodies = new Art.Sprite[] {body(LEGS, 0), body(LEGS, 1), body(LEGS_STEP, 0)};
		bodies[bob > 0 ? 1 : step ? 2 : 0].drawScaled(g, x, y, scale, color);

		if (!blink) {
			int eyeY = y + 2 * scale + bob + lookY;
			g.fill(x + LEFT_EYE * scale + lookX, eyeY, x + (LEFT_EYE + 1) * scale + lookX, eyeY + 2 * scale, Theme.INK);
			g.fill(x + RIGHT_EYE * scale + lookX, eyeY, x + (RIGHT_EYE + 1) * scale + lookX, eyeY + 2 * scale, Theme.INK);
		}
	}

	/** A small still buddy centred on the current origin, for spinning and scaling with the pose. */
	static void drawCentered(GuiGraphicsExtractor g, int color) {
		if (small == null) small = body(LEGS, 0, Theme.INK);

		small.draw(g, -WIDTH / 2, -HEIGHT / 2, color);
	}

	private static Art.Sprite body(String legs, int bob) {
		return body(legs, bob, 0);
	}

	/** White, so it can be tinted. With 0 for the eyes they are left out, to be drawn wherever they look. */
	private static Art.Sprite body(String legs, int bob, int eyes) {
		return Art.sprite(WIDTH, HEIGHT, canvas -> {
			for (int y = bob; y < HEIGHT; y++) {
				int row = (y - bob) / 2;
				String cells = row < BODY.length ? BODY[row] : legs;

				for (int x = 0; x < WIDTH; x++) {
					if (cells.charAt(x) == '#') canvas.set(x, y, -1);
				}
			}

			if (eyes == 0) return;
			canvas.fill(LEFT_EYE, 2, LEFT_EYE + 1, 4, eyes);
			canvas.fill(RIGHT_EYE, 2, RIGHT_EYE + 1, 4, eyes);
		});
	}
}
