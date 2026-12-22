package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** The hotbar: a strip of dusk with glass slots, and a buddy hugging the slot in your hand. */
public final class HotbarSkin {
	private static final Anim SELECTED = new Anim(0);
	private static int target;
	private static long hopped;

	private HotbarSkin() {
	}

	public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int color) {
		if (!Modules.HOTBAR.enabled() || !id.getNamespace().equals("minecraft")) return false;
		float alpha = (color >>> 24) / 255f;

		switch (id.getPath()) {
			case "hud/hotbar" -> {
				tray(g, x, y, w, alpha);
				for (int slot = 0; slot < 9; slot++) slot(g, x + 2 + slot * 20, y + 2, alpha);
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

	private static void tray(GuiGraphicsExtractor g, int x, int y, int w, float alpha) {
		Theme.box(g, x, y, w, 22, 3, Theme.withAlpha(Theme.pick(0x9C5540, 0xE5AE94), alpha));
		Dusk.draw(g, x + 1, y + 2, w - 2, 18, alpha);
		g.fill(x + 2, y + 1, x + w - 2, y + 2, Theme.withAlpha(Theme.pick(0x211F1E, 0xFAF9F5), alpha));
		g.fill(x + 2, y + 20, x + w - 2, y + 21, Theme.withAlpha(Theme.pick(0x3A2219, 0xE5AE94), alpha));
	}

	private static void slot(GuiGraphicsExtractor g, int x, int y, float alpha) {
		Theme.box(g, x, y, 18, 18, 2, Theme.withAlpha(Theme.pick(0x141413, 0xB98A72), alpha * Theme.pickAmount(0.6f, 0.35f)));
	}

	private static void offhand(GuiGraphicsExtractor g, int x, int y, float alpha) {
		tray(g, x, y, 22, alpha);
		slot(g, x + 2, y + 2, alpha);
	}

	private static void selection(GuiGraphicsExtractor g, int x, int y, float alpha) {
		// Measured from the middle of the screen, so resizing the window does not make it slide.
		int middle = g.guiWidth() / 2;
		int wanted = x - middle;

		if (wanted != target) {
			target = wanted;
			hopped = Util.getMillis();
		}

		float shown = SELECTED.to(wanted, 22);
		int look = (int) Math.signum(Math.round((wanted - shown) / 3));
		x = middle + Math.round(shown);
		float hop = Anim.progress(hopped, 0, 260);
		y -= Math.round(12 * hop * (1 - hop));

		int body = Theme.withAlpha(Theme.ACCENT, alpha);
		int shade = Theme.withAlpha(0xB85C3F, alpha);
		int eyes = Theme.withAlpha(Theme.INK, alpha);

		// Arms around the slot, then the head on top.
		Theme.box(g, x - 3, y + 10, 30, 6, 1, body);
		Theme.box(g, x, y - 1, 24, 24, 2, body);
		g.fill(x + 2, y + 21, x + 22, y + 23, shade);
		g.fill(x + 2, y - 1, x + 22, y, Theme.withAlpha(Theme.ACCENT_LIGHT, alpha));
		Theme.box(g, x + 3, y + 4, 18, 17, 1, Theme.withAlpha(Theme.pick(0x3A2A24, 0xF2D5C4), alpha));

		// Blinks every few seconds, and looks where it is going.
		int open = Modules.ANIMATIONS.enabled() && Util.getMillis() % 4000 < 130 ? 1 : 3;
		g.fill(x + 6 + look, y + 3 - open, x + 8 + look, y + 3, eyes);
		g.fill(x + 16 + look, y + 3 - open, x + 18 + look, y + 3, eyes);
	}
}
