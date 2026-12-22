package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** The hotbar floats over the bottom of the screen, and a buddy runs along it with your slot for a belly. */
public final class HotbarSkin {
	/** Room under the hotbar for the buddy's feet. */
	private static final int LIFT = 4;
	private static final Anim SELECTED = new Anim(0);
	private static int target;
	private static long hopped;

	private static Art.Themed bar;
	private static Art.Themed hand;
	private static Art.Themed buddy;
	private static Art.Sprite[] legs;

	private HotbarSkin() {
	}

	/** Moves the hotbar and everything that stands on it. */
	public static int lift() {
		return Modules.HOTBAR.enabled() ? LIFT : 0;
	}

	public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int color) {
		if (!Modules.HOTBAR.enabled()) return false;
		float alpha = (color >>> 24) / 255f;

		switch (id.getPath()) {
			case "hud/hotbar" -> {
				if (bar == null) bar = Art.themed(182, 22, (canvas, cream) -> tray(canvas, cream, 9));
				bar.draw(g, x, y, alpha);
			}
			case "hud/hotbar_selection" -> selection(g, x, y, alpha);
			// These pictures have a gap on the side of the hotbar, and an empty row on top.
			case "hud/hotbar_offhand_left" -> offhand(g, x, y + 1, alpha);
			case "hud/hotbar_offhand_right" -> offhand(g, x + 7, y + 1, alpha);
			default -> {
				return false;
			}
		}

		return true;
	}

	private static void offhand(GuiGraphicsExtractor g, int x, int y, float alpha) {
		if (hand == null) hand = Art.themed(22, 22, (canvas, cream) -> tray(canvas, cream, 1));
		hand.draw(g, x, y, alpha);
	}

	private static void tray(Art.Canvas c, boolean cream, int slots) {
		c.box(0, 0, c.w, c.h, 3, 0xFF000000 | Theme.tone(cream ? 0xD98B6B : 0xB85C3F));
		c.box(1, 0, c.w - 2, 1, 2, 0xFF000000 | Theme.tone(cream ? 0xF2B89C : 0xEB9A7C));
		Art.Canvas view = new Art.Canvas(c.w - 2, 20);
		Sunset.paint(view, Theme.palette(), cream, false);
		view.round(2);
		c.draw(view, 1, 1);

		for (int slot = 0; slot < slots; slot++) {
			int x = 3 + slot * 20;
			c.box(x, 3, 16, 16, 1, Theme.tone(cream ? 0xD0CF967A : 0xD0171210));
			c.fill(x + 1, 18, x + 15, 19, Theme.tone(cream ? 0xFFB06F52 : 0xFF6B4334));
		}
	}

	private static void selection(GuiGraphicsExtractor g, int x, int y, float alpha) {
		if (buddy == null) {
			buddy = Art.themed(30, 24, HotbarSkin::body);
			legs = new Art.Sprite[] {legs(0), legs(1), legs(2)};
		}

		// Measured from the middle of the screen, so resizing the window does not make it slide.
		float middle = g.guiWidth() / 2f;
		int wanted = Math.round((x - middle) * 2);

		if (wanted != target) {
			target = wanted;
			hopped = Util.getMillis();
		}

		float left = SELECTED.to(wanted, 20) / 2;
		float distance = wanted / 2f - left;
		boolean running = Math.abs(distance) > 0.5f;
		float hop = Anim.progress(hopped, 0, 220);

		g.pose().pushMatrix();
		g.pose().translate(Scale.snap(middle + left) - 3, Scale.snap(y - 8 * hop * (1 - hop)));
		legs[running ? 1 + (int) (Util.getMillis() / 60 % 2) : 0].draw(g, 0, 23, Art.tint(alpha));
		buddy.draw(g, 0, 0, alpha);

		// Blinks every few seconds, and looks where it is going.
		int look = running ? (int) Math.signum(distance) : 0;
		boolean blink = Modules.ANIMATIONS.enabled() && Util.getMillis() % 4000 < 130;
		int eyes = Theme.withAlpha(Theme.INK, alpha);
		g.fill(9 + look, blink ? 2 : 1, 11 + look, 3, eyes);
		g.fill(19 + look, blink ? 2 : 1, 21 + look, 3, eyes);
		g.pose().popMatrix();
	}

	private static void body(Art.Canvas c, boolean cream) {
		int body = Theme.accent();
		int shade = Theme.tone(0xFFB85C3F);
		c.box(0, 10, 30, 6, 1, body);
		c.fill(1, 15, 29, 16, shade);
		c.box(3, 0, 24, 24, 2, body);
		c.fill(5, 0, 25, 1, Theme.accentLight());
		c.fill(5, 23, 25, 24, shade);
		c.fill(4, 22, 26, 23, shade);
		// The belly is the slot, so the item has to stand out.
		c.box(7, 4, 16, 16, 1, 0xFF000000 | Theme.tone(cream ? 0xE2B096 : 0x3B2821));
		c.fill(8, 4, 22, 5, 0xFF000000 | Theme.tone(cream ? 0xCF967A : 0x2A1C17));
	}

	private static Art.Sprite legs(int step) {
		return Art.sprite(30, 4, canvas -> {
			for (int leg = 0; leg < 4; leg++) {
				int x = new int[] {6, 10, 18, 22}[leg];
				// Running lifts every other foot.
				int length = step == 0 ? 3 : (leg + step) % 2 == 0 ? 4 : 2;
				canvas.fill(x, 0, x + 2, length, Theme.tone(0xFFB85C3F));
			}
		});
	}
}
