package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Health, food, armor and experience. */
public final class HudSkin {
	/** Outline, light, body, dark, eye. */
	private static final String LETTERS = "klbdo";
	private static final String[] HEART = {
			"..kk.kk..",
			".kllkbbk.",
			"klbbbbbdk",
			"kbbobobdk",
			"kbbobobdk",
			".kbbbbdk.",
			"..kbbdk..",
			"...kdk...",
			"....k...."};
	private static final String[] COOKIE = {
			"..kkkkk..",
			".kllbbbk.",
			"klbbobbbk",
			"klobbbbbk",
			"kbbbbobdk",
			"kbbobbbdk",
			"kbbbbbodk",
			".kbbdddk.",
			"..kkkkk.."};
	private static final String[] VEST = {
			".kkk.kkk.",
			"klbbkbbdk",
			"klbbbbbdk",
			"kkbbbbbkk",
			".klbbbdk.",
			".klbbbdk.",
			".klbbbdk.",
			".kbbbddk.",
			"..kkkkk.."};
	private static final String[] WALKER = {
			"..kkkkkkk..",
			"..kbbbbbk..",
			".kkbobobkk.",
			".kbbbbbbbk.",
			".kkbbbbbkk.",
			"..kbkbkbk.."};
	private static final String[] WALKER_STEP = {
			"..kkkkkkk..",
			"..kbbbbbk..",
			".kkbobobkk.",
			".kbbbbbbbk.",
			".kkbbbbbkk.",
			"...kbkbk..."};
	private static final int EDGE = 0xFF1B1614;
	private static final int CREAM_EDGE = 0xFF8A4A34;
	private static final int EMPTY = 0xFF45322B;

	/** What each vanilla icon turns into, with and without faces. */
	private static final Map<Identifier, Art.Themed> FACES = new HashMap<>();
	private static final Map<Identifier, Art.Themed> PLAIN = new HashMap<>();
	private static final Map<Integer, Art.Themed> BADGES = new HashMap<>();
	private static Art.Themed track;
	private static Art.Sprite filling;
	private static Art.Sprite effect;
	private static Art.Sprite[] walker;

	/** Whole levels plus the part in the bar, so it runs through the end when you level up. */
	private static Anim experience = new Anim(0);

	private HudSkin() {
	}

	public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int color) {
		String path = id.getPath();
		if (path.startsWith("hud/heart/")) return Modules.HEARTS.enabled() && icon(g, id, x, y, color);
		if (path.startsWith("hud/food_") || path.startsWith("hud/armor_")) return Modules.FOOD.enabled() && icon(g, id, x, y, color);

		if (path.startsWith("hud/effect_background") && Modules.CREAM_MODE.enabled()) {
			if (effect == null) effect = Art.sprite(24, 24, canvas -> {
				canvas.box(0, 0, 24, 24, 3, Theme.tone(0xFFD98B6B));
				canvas.box(1, 1, 22, 22, 2, Theme.tone(0xFFFFF6EC));
			});
			effect.draw(g, x, y, color);
			return true;
		}

		if (!Modules.XP_BAR.enabled()) return false;
		float alpha = (color >>> 24) / 255f;

		switch (path) {
			case "hud/experience_bar_background" -> experience(g, x, y, w, alpha);
			case "hud/jump_bar_background", "hud/locator_bar_background" -> track(g, x, y, alpha);
			case "hud/jump_bar_cooldown" -> filling(g, x, y, w, 0xFF8F8C85, alpha);
			default -> {
				return false;
			}
		}

		return true;
	}

	public static boolean spritePart(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int color) {
		if (!Modules.XP_BAR.enabled()) return false;

		switch (id.getPath()) {
			// Already drawn along with its background.
			case "hud/experience_bar_progress" -> { }
			case "hud/jump_bar_progress" -> filling(g, x, y, w, -1, (color >>> 24) / 255f);
			default -> {
				return false;
			}
		}

		return true;
	}

	private static boolean icon(GuiGraphicsExtractor g, Identifier id, int x, int y, int color) {
		Map<Identifier, Art.Themed> icons = Modules.BUDDY_HEARTS.value ? FACES : PLAIN;
		Art.Themed sprite = icons.get(id);

		if (sprite == null) {
			sprite = Art.themed(9, 9, (canvas, cream) -> paint(canvas, id.getPath().substring(4), icons == FACES, cream));
			icons.put(id, sprite);
		}

		sprite.draw(g, x, y, (color >>> 24) / 255f);
		return true;
	}

	private static void paint(Art.Canvas c, String name, boolean face, boolean cream) {
		if (name.startsWith("armor_")) {
			paint(c, VEST, name, cream ? 0xFF8E9AA8 : 0xFFD6CFBF, EMPTY, 0, 5, cream);
		} else if (name.startsWith("food_")) {
			// The food bar fills up from the right.
			boolean rotten = name.endsWith("_hunger");
			paint(c, COOKIE, name, rotten ? 0xFF9BA63C : 0xFFDDA066, rotten ? 0xFF4F5A22 : 0xFF6E3B27, 4, 9, cream);
		} else {
			boolean withered = name.contains("withered");
			int body = withered ? 0xFF55504E
					: name.contains("poisoned") ? 0xFF9BA63C
					: name.contains("frozen") ? 0xFF7CC8E0
					: name.contains("absorbing") ? 0xFFE8B84A
					: name.contains("vehicle") ? 0xFFC9A27E : Theme.tone(0xFFE06C4C);
			if (name.endsWith("_blinking")) body = Theme.mix(body, Theme.CREAM, 0.5f);
			// Hardcore hearts have glowing eyes.
			int eyes = !face ? body : withered || name.contains("hardcore") ? Theme.CREAM : EDGE;
			boolean fromRight = name.contains("vehicle");
			paint(c, HEART, name, body, eyes, fromRight ? 4 : 0, fromRight ? 9 : 5, cream);
		}
	}

	/** Half icons only have columns {@code from} to {@code to}, over an empty one that is already there. */
	private static void paint(Art.Canvas c, String[] shape, String name, int body, int eyes, int from, int to, boolean cream) {
		int outline = Theme.tone(cream ? CREAM_EDGE : EDGE);
		int edge = name.endsWith("_blinking") ? cream ? Theme.accent() : Theme.CREAM : outline;

		if (name.contains("container") || name.contains("_empty")) {
			int empty = Theme.tone(cream ? 0xFFF0D3C3 : EMPTY);
			c.picture(shape, 0, 0, LETTERS, edge, Theme.tone(cream ? 0xFFE3BFAB : 0xFF2E211C), empty, empty, empty);
			return;
		}

		c.picture(shape, 0, 0, LETTERS, edge, Theme.mix(body, Theme.CREAM, 0.55f), body, Theme.mix(body, EDGE, 0.3f), eyes);

		if (name.contains("half")) {
			c.fill(0, 0, from, 9, 0);
			c.fill(to, 0, 9, 9, 0);
		}
	}

	public static int level(int vanilla) {
		return Modules.XP_BAR.enabled() ? Theme.pick(0xFFFFC9A8, 0xFF9A3F24) : vanilla;
	}

	public static int levelOutline(int vanilla) {
		return Modules.XP_BAR.enabled() ? Theme.pick(vanilla, 0xFFFFF6EC) : vanilla;
	}

	/** A little plate for the level number, which vanilla draws right after this. */
	public static void badge(GuiGraphicsExtractor g, Font font, int level) {
		int width = font.width(String.valueOf(level)) + 7;
		Art.Themed badge = BADGES.computeIfAbsent(Math.min(width, 100), w -> Art.themed(w, 13, (canvas, cream) -> {
			canvas.box(0, 0, w, 13, 2, Theme.tone(cream ? CREAM_EDGE : EDGE));
			canvas.box(1, 1, w - 2, 11, 1, Theme.tone(cream ? 0xFFD98B6B : 0xFFB85C3F));
			canvas.fill(2, 1, w - 2, 2, Theme.accentLight());
			canvas.box(2, 2, w - 4, 9, 1, Theme.tone(cream ? 0xFFFFF6EC : 0xFF3B2821));
		}));
		badge.draw(g, (g.guiWidth() - width + 6) / 2 - 3, g.guiHeight() - 38, 1);
	}

	private static void track(GuiGraphicsExtractor g, int x, int y, float alpha) {
		if (track == null) {
			track = Art.themed(182, 5, (canvas, cream) -> {
				canvas.box(0, 0, 182, 5, 1, Theme.tone(cream ? CREAM_EDGE : EDGE));
				canvas.fill(1, 1, 181, 4, Theme.tone(cream ? 0xFFF5DFD2 : 0xFF3B2A24));
				canvas.fill(1, 3, 181, 4, Theme.tone(cream ? 0xFFFFF6EC : 0xFF4E382F));
				// Ten steps to the next level.
				for (int i = 1; i < 10; i++) canvas.fill(i * 18 + 1, 1, i * 18 + 2, 4, Theme.tone(cream ? 0xFFD9A58C : EDGE));
			});
			filling = Art.sprite(182, 5, canvas -> {
				for (int i = 1; i < 181; i++) {
					int color = Theme.mix(Theme.tone(0xFFC4573A), Theme.tone(0xFFF5B567), i / 180f);
					canvas.set(i, 1, Theme.mix(color, Theme.CREAM, 0.45f));
					canvas.set(i, 2, color);
					canvas.set(i, 3, Theme.mix(color, EDGE, 0.2f));
				}
			});
			walker = new Art.Sprite[] {walker(WALKER), walker(WALKER_STEP)};
		}

		track.draw(g, x, y, alpha);
	}

	private static Art.Sprite walker(String[] rows) {
		return Art.sprite(11, 6, canvas -> canvas.picture(rows, 0, 0, LETTERS, EDGE, 0, Theme.CREAM, 0, EDGE));
	}

	private static void filling(GuiGraphicsExtractor g, int x, int y, int w, int tint, float alpha) {
		if (filling != null) filling.draw(g, x, y, 0, Math.min(w, 182), Theme.withAlpha(tint, alpha));
	}

	private static void experience(GuiGraphicsExtractor g, int x, int y, int w, float alpha) {
		track(g, x, y, alpha);
		var player = Minecraft.getInstance().player;
		if (player == null) return;

		float target = player.experienceLevel + player.experienceProgress;
		// Too far to run, such as after joining a world or dying.
		if (Math.abs(target - experience.get()) > 3) experience = new Anim(target);
		float shown = experience.to(target, 6);
		float filled = (shown - (float) Math.floor(shown)) * w;
		filling(g, x, y, Math.round(filled), -1, alpha);

		boolean step = Math.abs(target - shown) > 0.004f && Util.getMillis() / 90 % 2 == 0;
		g.pose().pushMatrix();
		g.pose().translate(Scale.snap(x + Math.clamp(filled - 5, 0, w - 11)), y - 1);
		walker[step ? 1 : 0].draw(g, 0, 0, Art.tint(alpha));
		g.pose().popMatrix();
	}
}
