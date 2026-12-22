package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Repaints the pieces that Minecraft's own menus are built from. */
public final class VanillaSkin {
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
		// Advancement pop-ups are coloured plates, made for white text.
		if (id.getPath().startsWith("advancements/") && id.getPath().contains("box")) Ink.offCream();

		switch (id.getPath()) {
			case "widget/button", "widget/realms_button" -> button(g, x, y, w, h, card(), 0, alpha);
			case "widget/button_highlighted", "widget/realms_button_highlighted" -> button(g, x, y, w, h, cardLit(), Theme.accent(), alpha);
			case "widget/button_disabled", "widget/realms_button_disabled" -> button(g, x, y, w, h, cardOff(), 0, alpha);
			case "widget/slider" -> framed(g, x, y, w, h, inside(), track(), alpha);
			case "widget/slider_highlighted" -> framed(g, x, y, w, h, inside(), Theme.accent(), alpha);
			case "widget/slider_handle" -> Theme.box(g, x, y, w, h, 2, fade(Theme.accent(), alpha));
			case "widget/slider_handle_highlighted" -> Theme.box(g, x, y, w, h, 2, fade(Theme.accentLight(), alpha));
			case "widget/text_field" -> framed(g, x, y, w, h, inside(), track(), alpha);
			case "widget/text_field_highlighted" -> framed(g, x, y, w, h, inside(), Theme.accent(), alpha);
			case "widget/checkbox" -> framed(g, x, y, w, h, inside(), track(), alpha);
			case "widget/checkbox_highlighted" -> framed(g, x, y, w, h, inside(), Theme.accent(), alpha);
			case "widget/checkbox_selected" -> checked(g, x, y, w, h, Theme.accent(), alpha);
			case "widget/checkbox_selected_highlighted" -> checked(g, x, y, w, h, Theme.accentLight(), alpha);
			case "widget/scroller_background" -> Theme.box(g, x, y, w, h, 1, fade(pick(Theme.INK, 0xFFEBD5C8), alpha));
			case "widget/scroller" -> Theme.box(g, x, y, w, h, 1, fade(Theme.accent(), alpha));
			case "widget/tab" -> tab(g, x, y, w, h, cardOff(), 0, alpha);
			case "widget/tab_highlighted" -> tab(g, x, y, w, h, cardLit(), 0, alpha);
			case "widget/tab_selected", "widget/tab_selected_highlighted" -> tab(g, x, y, w, h, card(), Theme.accent(), alpha);
			case "popup/background" -> framed(g, x, y, w, h, pick(0xFF262624, Theme.CREAM), Theme.accent(), alpha);
			// Tooltip sprites have 8 empty pixels on every side. The background brings its own frame.
			case "tooltip/background" -> framed(g, x + 8, y + 8, w - 16, h - 16, inside(), Theme.accent(), alpha);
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
			case "textures/gui/menu_background.png", "textures/gui/inworld_menu_background.png" -> {
				Ink.onCream();
				g.fill(x, y, x + w, y + h, pick(0x8C1F1E1D, 0xC8FAF9F5));
			}
			case "textures/gui/menu_list_background.png", "textures/gui/inworld_menu_list_background.png" -> g.fill(x, y, x + w, y + h, pick(0x661F1E1D, 0x50E9BFA6));
			case "textures/gui/tab_header_background.png" -> {
				Ink.onCream();
				g.fill(x, y, x + w, y + h, pick(Theme.INK, 0xFFF5E6DC));
			}
			case "textures/gui/header_separator.png", "textures/gui/inworld_header_separator.png" ->
					g.fill(x, y + h - 1, x + w, y + h, Theme.accent());
			case "textures/gui/footer_separator.png", "textures/gui/inworld_footer_separator.png" ->
					g.fill(x, y, x + w, y + 1, Theme.accent());
			default -> {
				return false;
			}
		}

		return true;
	}

	/** Lights up the world behind inventories. Returns false to leave Minecraft's dark shade. */
	public static boolean shade(GuiGraphicsExtractor g) {
		if (!active()) return false;
		Ink.onCream();
		if (!Ink.dark()) return false;
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0xB8FAF9F5);
		return true;
	}

	/** The outline or the inside of the selected row in a list. */
	public static int selection(int vanilla, boolean outline) {
		if (!active()) return vanilla;
		return outline ? Theme.accent() : card();
	}

	/** Cream only where the text turns dark along with it. */
	private static int pick(int dark, int cream) {
		return Ink.dark() ? Theme.pick(dark, cream) : Theme.tone(dark);
	}

	private static int card() {
		return pick(0xFF30302E, 0xFFF5DFD2);
	}

	private static int cardLit() {
		return pick(0xFF46433E, 0xFFFBCDB6);
	}

	private static int cardOff() {
		return pick(0xFF252422, 0xFFEBE7DD);
	}

	static int track() {
		return pick(0xFF55534E, 0xFFD9B29C);
	}

	/** The inside of text fields, tooltips and other frames. */
	static int inside() {
		return pick(Theme.INK, 0xFFFFFDF9);
	}

	private static int fade(int color, float alpha) {
		return Theme.withAlpha(color, alpha);
	}

	private static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int underline, float alpha) {
		Theme.box(g, x, y, w, h, 3, fade(fill, alpha));
		if (underline != 0) g.fill(x + 4, y + h - 2, x + w - 4, y + h - 1, fade(underline, alpha));
	}

	static void framed(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int frame, float alpha) {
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
