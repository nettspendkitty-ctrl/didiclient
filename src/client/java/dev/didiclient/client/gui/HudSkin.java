package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Health and experience. */
public final class HudSkin {
	/** 7 by 7, inside the 9 by 9 outline. An o is an eye. */
	private static final String[] BUDDY = {
			".#####.",
			".#o#o#.",
			"##o#o##",
			"#######",
			".#####.",
			".#####.",
			".#.#.#."};
	private static final String[] HEART = {
			".##.##.",
			"#######",
			"#######",
			"#######",
			".#####.",
			"..###..",
			"...#..."};
	private static final String[] WALKER = {
			".#######.",
			".#o###o#.",
			"#########",
			".#######.",
			".#.#.#.#."};
	private static final String[] WALKER_STEP = {
			".#######.",
			".#o###o#.",
			"#########",
			".#######.",
			"..#.#.#.."};

	/** Whole levels plus the part in the bar, so it runs through the end when you level up. */
	private static Anim experience = new Anim(0);

	private HudSkin() {
	}

	public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int color) {
		if (!id.getNamespace().equals("minecraft") || !id.getPath().startsWith("hud/")) return false;
		String path = id.getPath().substring(4);
		float alpha = (color >>> 24) / 255f;
		if (path.startsWith("heart/")) return Modules.HEARTS.enabled() && heart(g, path.substring(6), x, y, alpha);
		if (!Modules.XP_BAR.enabled()) return false;

		switch (path) {
			case "experience_bar_background" -> experience(g, x, y, w, alpha);
			case "jump_bar_background", "locator_bar_background" -> track(g, x, y, w, alpha);
			case "jump_bar_cooldown" -> filling(g, x, y, w, w, 0xFF6B6963, alpha);
			default -> {
				return false;
			}
		}

		return true;
	}

	public static boolean spritePart(GuiGraphicsExtractor g, Identifier id, int fullW, int x, int y, int w, int color) {
		if (!id.getNamespace().equals("minecraft") || !Modules.XP_BAR.enabled()) return false;

		switch (id.getPath()) {
			// Already drawn along with its background.
			case "hud/experience_bar_progress" -> { }
			case "hud/jump_bar_progress" -> filling(g, x, y, fullW, w, Theme.ACCENT, (color >>> 24) / 255f);
			default -> {
				return false;
			}
		}

		return true;
	}

	public static int level(int vanilla) {
		return Modules.XP_BAR.enabled() ? Theme.ACCENT_LIGHT : vanilla;
	}

	private static void track(GuiGraphicsExtractor g, int x, int y, int w, float alpha) {
		Theme.box(g, x, y, w, 5, 1, Theme.withAlpha(Theme.INK, alpha));
		g.fill(x + 1, y + 1, x + w - 1, y + 4, Theme.withAlpha(0x4A3A33, alpha));
	}

	private static void filling(GuiGraphicsExtractor g, int x, int y, int fullW, int w, int color, float alpha) {
		int end = x + Math.min(w, fullW - 1);
		if (end <= x + 1) return;
		g.fill(x + 1, y + 1, end, y + 4, Theme.withAlpha(color, alpha));
		g.fill(x + 1, y + 1, end, y + 2, Theme.withAlpha(Theme.mix(color, Theme.CREAM, 0.35f), alpha));
	}

	private static void experience(GuiGraphicsExtractor g, int x, int y, int w, float alpha) {
		track(g, x, y, w, alpha);
		var player = Minecraft.getInstance().player;
		if (player == null) return;

		float target = player.experienceLevel + player.experienceProgress;
		// Too far to run, such as after joining a world or dying.
		if (Math.abs(target - experience.get()) > 3) experience = new Anim(target);
		float shown = experience.to(target, 6);
		int filled = Math.round((shown - (float) Math.floor(shown)) * w);
		filling(g, x, y, w, filled, Theme.ACCENT, alpha);

		boolean step = Math.abs(target - shown) > 0.004f && System.currentTimeMillis() / 90 % 2 == 0;
		int walkerX = x + Math.clamp(filled - 4, 0, w - 9);
		picture(g, step ? WALKER_STEP : WALKER, walkerX, y - 1, 9, Theme.withAlpha(Theme.CREAM, alpha), Theme.withAlpha(Theme.INK, alpha));
	}

	private static boolean heart(GuiGraphicsExtractor g, String name, int x, int y, float alpha) {
		String[] shape = Modules.BUDDY_HEARTS.value ? BUDDY : HEART;
		boolean blinking = name.endsWith("_blinking");

		if (name.contains("container")) {
			int edge = Theme.withAlpha(blinking ? Theme.CREAM : 0x141413, alpha);
			// The outline is the shape itself, nudged one pixel each way.
			for (int[] nudge : new int[][] {{0, 1}, {2, 1}, {1, 0}, {1, 2}}) {
				picture(g, shape, x + nudge[0], y + nudge[1], 7, edge, edge);
			}

			int empty = Theme.withAlpha(0x3A2E29, alpha);
			picture(g, shape, x + 1, y + 1, 7, empty, empty);
			return true;
		}

		boolean withered = name.startsWith("withered");
		int body = withered ? 0xFF55504E
				: name.startsWith("poisoned") ? 0xFF9BA63C
				: name.startsWith("frozen") ? 0xFF7CC8E0
				: name.startsWith("absorbing") ? 0xFFE8B84A
				: name.startsWith("vehicle") ? 0xFFC9A27E : Theme.ACCENT;
		if (blinking) body = Theme.mix(body, Theme.CREAM, 0.5f);
		// Hardcore buddies have glowing eyes.
		int eyes = withered || name.contains("hardcore") ? Theme.CREAM : Theme.INK;
		// The vehicle's hearts fill up from the right, like the food bar.
		boolean half = name.contains("half");
		int from = half && name.startsWith("vehicle") ? 3 : 0;
		int to = half && from == 0 ? 4 : 7;
		picture(g, shape, x + 1, y + 1, from, to, Theme.withAlpha(body, alpha), Theme.withAlpha(eyes, alpha));
		if (from == 0) g.fill(x + 2, y + 1, x + 3, y + 2, Theme.withAlpha(Theme.mix(body, Theme.CREAM, 0.6f), alpha));
		return true;
	}

	private static void picture(GuiGraphicsExtractor g, String[] rows, int x, int y, int width, int color, int eyes) {
		picture(g, rows, x, y, 0, width, color, eyes);
	}

	/** Draws columns {@code from} to {@code to}, with runs of the same pixel as one rectangle. */
	private static void picture(GuiGraphicsExtractor g, String[] rows, int x, int y, int from, int to, int color, int eyes) {
		for (int row = 0; row < rows.length; row++) {
			int start = from;

			for (int i = from + 1; i <= to; i++) {
				char pixel = rows[row].charAt(start);
				if (i < to && rows[row].charAt(i) == pixel) continue;
				if (pixel != '.') g.fill(x + start, y + row, x + i, y + row + 1, pixel == 'o' ? eyes : color);
				start = i;
			}
		}
	}
}
