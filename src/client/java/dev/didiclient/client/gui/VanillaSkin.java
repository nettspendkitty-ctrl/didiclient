package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Repaints the pieces that Minecraft's own menus are built from. Those menus write their text in white,
 * so this always uses the dark palette, even in cream mode.
 */
public final class VanillaSkin {
	private static final int CARD = 0xFF30302E;
	private static final int CARD_LIT = 0xFF46433E;
	private static final int CARD_OFF = 0xFF252422;
	private static final int TRACK = 0xFF55534E;
	private static final int SCREEN_TINT = 0x8C1F1E1D;
	private static final int LIST_TINT = 0x661F1E1D;

	private VanillaSkin() {
	}

	/** Only menus are themed, never the HUD. */
	public static boolean active() {
		return Modules.THEMED_MENUS.enabled() && Minecraft.getInstance().gui.screen() != null;
	}

	/** Draws our version of a widget sprite. Returns false for sprites we leave alone. */
	public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int tint) {
		if (!id.getNamespace().equals("minecraft") || !active()) return false;
		float alpha = (tint >>> 24) / 255f;

		switch (id.getPath()) {
			case "widget/button", "widget/realms_button" -> button(g, x, y, w, h, CARD, 0, alpha);
			case "widget/button_highlighted", "widget/realms_button_highlighted" -> button(g, x, y, w, h, CARD_LIT, Theme.ACCENT, alpha);
			case "widget/button_disabled", "widget/realms_button_disabled" -> button(g, x, y, w, h, CARD_OFF, 0, alpha);
			case "widget/slider" -> framed(g, x, y, w, h, Theme.INK, TRACK, alpha);
			case "widget/slider_highlighted" -> framed(g, x, y, w, h, Theme.INK, Theme.ACCENT, alpha);
			case "widget/slider_handle" -> Theme.box(g, x, y, w, h, 2, fade(Theme.ACCENT, alpha));
			case "widget/slider_handle_highlighted" -> Theme.box(g, x, y, w, h, 2, fade(Theme.ACCENT_LIGHT, alpha));
			case "widget/text_field" -> framed(g, x, y, w, h, Theme.INK, TRACK, alpha);
			case "widget/text_field_highlighted" -> framed(g, x, y, w, h, Theme.INK, Theme.ACCENT, alpha);
			case "widget/checkbox" -> framed(g, x, y, w, h, Theme.INK, TRACK, alpha);
			case "widget/checkbox_highlighted" -> framed(g, x, y, w, h, Theme.INK, Theme.ACCENT, alpha);
			case "widget/checkbox_selected" -> checked(g, x, y, w, h, Theme.ACCENT, alpha);
			case "widget/checkbox_selected_highlighted" -> checked(g, x, y, w, h, Theme.ACCENT_LIGHT, alpha);
			case "widget/scroller_background" -> Theme.box(g, x, y, w, h, 1, fade(Theme.INK, alpha));
			case "widget/scroller" -> Theme.box(g, x, y, w, h, 1, fade(Theme.ACCENT, alpha));
			case "widget/tab" -> tab(g, x, y, w, h, CARD_OFF, 0, alpha);
			case "widget/tab_highlighted" -> tab(g, x, y, w, h, CARD_LIT, 0, alpha);
			case "widget/tab_selected", "widget/tab_selected_highlighted" -> tab(g, x, y, w, h, CARD, Theme.ACCENT, alpha);
			case "popup/background" -> framed(g, x, y, w, h, 0xFF262624, Theme.ACCENT, alpha);
			// Tooltip sprites have 8 empty pixels on every side. The background brings its own frame.
			case "tooltip/background" -> framed(g, x + 8, y + 8, w - 16, h - 16, Theme.INK, Theme.ACCENT, alpha);
			case "tooltip/frame" -> { }
			default -> {
				return false;
			}
		}

		return true;
	}

	/** Draws our version of a background texture. Returns false for textures we leave alone. */
	public static boolean texture(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h) {
		if (!id.getNamespace().equals("minecraft") || !active()) return false;

		switch (id.getPath()) {
			case "textures/gui/menu_background.png", "textures/gui/inworld_menu_background.png" -> g.fill(x, y, x + w, y + h, SCREEN_TINT);
			case "textures/gui/menu_list_background.png", "textures/gui/inworld_menu_list_background.png" -> g.fill(x, y, x + w, y + h, LIST_TINT);
			case "textures/gui/tab_header_background.png" -> g.fill(x, y, x + w, y + h, Theme.INK);
			case "textures/gui/header_separator.png", "textures/gui/inworld_header_separator.png" ->
					g.fill(x, y + h - 1, x + w, y + h, Theme.ACCENT);
			case "textures/gui/footer_separator.png", "textures/gui/inworld_footer_separator.png" ->
					g.fill(x, y, x + w, y + 1, Theme.ACCENT);
			default -> {
				return false;
			}
		}

		return true;
	}

	/** The outline or the inside of the selected row in a list. */
	public static int selection(int vanilla, boolean outline) {
		if (!active()) return vanilla;
		return outline ? Theme.ACCENT : CARD;
	}

	private static int fade(int color, float alpha) {
		return Theme.withAlpha(color, alpha);
	}

	private static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int underline, float alpha) {
		Theme.box(g, x, y, w, h, 3, fade(fill, alpha));
		if (underline != 0) g.fill(x + 4, y + h - 2, x + w - 4, y + h - 1, fade(underline, alpha));
	}

	private static void framed(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int frame, float alpha) {
		Theme.box(g, x, y, w, h, 2, fade(frame, alpha));
		Theme.box(g, x + 1, y + 1, w - 2, h - 2, 1, fade(fill, alpha));
	}

	private static void checked(GuiGraphicsExtractor g, int x, int y, int w, int h, int color, float alpha) {
		Theme.box(g, x, y, w, h, 2, fade(color, alpha));
		int left = x + w / 2 - 4;
		int middle = y + h / 2;

		// A pixel tick: three steps down, then five up.
		for (int i = 0; i < 8; i++) {
			int down = i < 3 ? i : 4 - i;
			g.fill(left + i, middle + down, left + i + 1, middle + down + 2, fade(Theme.CREAM, alpha));
		}
	}

	private static void tab(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int line, float alpha) {
		g.fill(x + 1, y + 1, x + w - 1, y + h, fade(fill, alpha));
		if (line != 0) g.fill(x + 1, y, x + w - 1, y + 2, fade(line, alpha));
	}
}
