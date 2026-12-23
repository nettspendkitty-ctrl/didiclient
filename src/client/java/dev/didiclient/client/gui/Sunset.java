package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.didiclient.client.DidiClient;
import dev.didiclient.client.module.Modules;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** The view behind panels and the hotbar: a striped sun going down behind hills and pine trees. */
public final class Sunset {
	private static final int SHADOW = 6;
	private static final int[] DARK_SKY = {0x2B2226, 0x3A2628, 0x57302A, 0x86442F, 0xB5603F};
	private static final int[] CREAM_SKY = {0xFAF9F5, 0xFBF1E8, 0xF9DFCC, 0xF3BF9F, 0xEA9C78};
	private static final int[] DARK_HILLS = {0x6B3729, 0x43251D, 0x261814};
	private static final int[] CREAM_HILLS = {0xE3A588, 0xD08C6D, 0xBC7657};
	private static final int[] DARK_SUN = {0xD9895C, 0xA8512F};
	private static final int[] CREAM_SUN = {0xFFF6E0, 0xF7C4A0};
	/** Which pixels change first when one colour fades into the next, for a fade in old pixel art style. */
	private static final int[] DITHER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

	private static final Map<Integer, Identifier> DARK = new HashMap<>();
	private static final Map<Integer, Identifier> CREAM = new HashMap<>();

	private Sunset() {
	}

	/** A panel like the inventory: the view in a frame that is lit from above. */
	public static void framed(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		panel(g, x, y, w, h);
		int side = Theme.accent();
		g.fill(x + 1, y, x + w - 1, y + 1, Theme.accentLight());
		g.fill(x, y + 1, x + 1, y + h - 1, side);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, side);
		g.fill(x + 1, y + h - 1, x + w - 1, y + h, Theme.tone(0xFFB85C3F));
	}

	/** Something to read on in front of the view, like the slots of the inventory. */
	public static void tile(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		Theme.box(g, x, y, w, h, 2, Theme.pick(Theme.tone(0xD8171210), Theme.tone(0xD8FFF6EC)));
		g.fill(x + 2, y + h - 1, x + w - 2, y + h, Theme.pick(Theme.tone(0xFF6B4334), Theme.tone(0xFFB87A5D)));
	}

	/** The back of a whole panel, with a soft shadow around it. */
	static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		float amount = Theme.creamAmount();
		if (amount < 1) panel(g, x, y, w, h, false, 1);
		if (amount > 0) panel(g, x, y, w, h, true, amount);
		if (!Modules.ANIMATIONS.enabled()) return;

		// The other stars are part of the picture. These few twinkle.
		for (int i = 0; i < 6; i++) {
			int hash = (i + 1) * 0x9E3779B1;
			int starX = x + 5 + Math.floorMod(hash >>> 8, w - 10);
			int starY = y + 5 + Math.floorMod(hash >>> 3, Math.max(1, h / 3));
			float twinkle = 0.5f + 0.5f * (float) Math.sin(Util.getMillis() / 700.0 + i * 1.7);
			g.fill(starX, starY, starX + 1, starY + 1, Theme.withAlpha(Theme.pick(Theme.CREAM, Theme.ACCENT), twinkle * 0.9f));
		}
	}

	private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean cream, float alpha) {
		int fullW = w + SHADOW * 2;
		int fullH = h + SHADOW * 2;
		Map<Integer, Identifier> ids = cream ? CREAM : DARK;
		Identifier id = ids.computeIfAbsent(w << 16 | h, _ -> id(w, h, cream));
		if (Art.picture(id, () -> image(w, h, Theme.palette(), cream)) == null) return;
		g.blit(RenderPipelines.GUI_TEXTURED, id, x - SHADOW, y - SHADOW, 0, 0, fullW, fullH, fullW, fullH, fullW, fullH, Art.tint(alpha));
	}

	private static Identifier id(int w, int h, boolean cream) {
		return DidiClient.id("sunset/" + (cream ? "cream" : "dark") + "/" + w + "x" + h);
	}

	static void prepare(int w, int h, boolean cream) {
		Palette palette = Theme.palette();
		Art.prepare(id(w, h, cream), () -> image(w, h, palette, cream));
	}

	private static NativeImage image(int w, int h, Palette palette, boolean cream) {
		Art.Canvas canvas = new Art.Canvas(w + SHADOW * 2, h + SHADOW * 2);

		for (int i = 0; i < SHADOW; i++) {
			canvas.box(i, i + 1, canvas.w - i * 2, canvas.h - i * 2 - 1, 4, (i + 1) * 0x0C << 24);
		}

		Art.Canvas view = new Art.Canvas(w - 2, h - 2);
		paint(view, palette, cream, true);
		canvas.draw(view, SHADOW + 1, SHADOW + 1);

		NativeImage image = new NativeImage(canvas.w, canvas.h, true);
		canvas.copyTo(image, 0, 0);
		return image;
	}

	static void paint(Art.Canvas c, Palette palette, boolean cream, boolean trees) {
		int[] sky = palette.tone(cream ? CREAM_SKY : DARK_SKY);
		int[] hills = palette.tone(cream ? CREAM_HILLS : DARK_HILLS);
		int star = cream ? palette.accent() : Theme.CREAM;
		int[] sun = palette.tone(cream ? CREAM_SUN : DARK_SUN);

		for (int y = 0; y < c.h; y++) {
			for (int x = 0; x < c.w; x++) c.set(x, y, 0xFF000000 | sky(sky, y / (float) c.h, x, y));
		}

		for (int i = 0; i < c.w * c.h / 1100; i++) {
			int hash = (i + 20) * 0x9E3779B1;
			int y = Math.floorMod(hash >>> 3, Math.max(1, c.h / 2));
			c.set(Math.floorMod(hash >>> 9, c.w), y, 0xFF000000 | Theme.mix(sky(sky, y / (float) c.h, 0, 0), star, i % 3 == 0 ? 0.55f : 0.25f));
		}

		int radius = Math.max(5, Math.round(c.h * 0.24f));
		int sunX = Math.round(c.w * 0.7f);
		int sunY = Math.round(c.h * 0.74f);

		for (int y = -radius; y <= radius; y++) {
			// Stripes that get thicker towards the ground.
			if (y > 0 && radius > 8 && y % 6 < 1 + y * 3 / radius) continue;

			for (int x = -radius; x <= radius; x++) {
				if (x * x + y * y > radius * radius + radius / 2) continue;
				c.set(sunX + x, sunY + y, 0xFF000000 | Theme.mix(sun[0], sun[1], (y + radius) / (radius * 1.6f)));
			}
		}

		hills(c, hills[0], c.h * 0.28f, 0.031, 0.4, false);
		hills(c, hills[1], c.h * 0.19f, 0.043, 2.1, trees);
		hills(c, hills[2], c.h * 0.10f, 0.058, 4.0, trees);
	}

	private static int sky(int[] colors, float height, int x, int y) {
		// Four steps between each pair of colours.
		float level = height * height * 0.35f + height * 0.65f;
		float steps = level * (colors.length - 1) * 4;
		int step = (int) (steps + (DITHER[(y & 3) * 4 + (x & 3)] + 0.5f) / 16);
		int color = Math.min(colors.length - 2, step / 4);
		return Theme.mix(colors[color], colors[color + 1], (step - color * 4) / 4f);
	}

	private static void hills(Art.Canvas c, int color, float base, double frequency, double phase, boolean trees) {
		int nextTree = 6;

		for (int x = 0; x < c.w; x++) {
			int height = height(x, base, frequency, phase);
			c.fill(x, c.h - height, x + 1, c.h, 0xFF000000 | color);
			if (!trees || x != nextTree) continue;
			int hash = (x + (int) base) * 0x9E3779B1 >>> 5;
			nextTree += 7 + Math.floorMod(hash, 17);
			int size = 5 + Math.floorMod(hash >>> 6, 4);

			for (int row = 0; row < size; row++) {
				int half = (row + 1) / 2 - (row % 3 == 2 ? 1 : 0);
				c.fill(x - half, c.h - height - size + row + 1, x + half + 1, c.h - height - size + row + 2, 0xFF000000 | color);
			}
		}
	}

	private static int height(int x, float base, double frequency, double phase) {
		return Math.max(1, Math.round(base * (1 + 0.28f * (float) (Math.sin(x * frequency + phase) + Math.sin(x * frequency * 0.37 + phase * 2)))));
	}
}
