package dev.didiclient.client.module;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.didiclient.client.hud.BuddyHud;
import java.util.List;

/** Every module in the client. Add new ones here and they show up in the menu by themselves. */
public final class Modules {
	public static final Setting.Slider CLICK_AMOUNT = new Setting.Slider("Buddies per click", 8, 1, 20, 1);
	/** 2 suits the window; every step is one more real pixel per buddy pixel, which keeps it sharp. */
	public static final Setting.Slider CURSOR_SIZE = new Setting.Slider("Cursor size", 2, 1, 8, 1);
	public static final Setting.Choice FONT_STYLE = new Setting.Choice("Style",
			"Minecraft", "Rounded", "Clean", "Pixel", "Terminal", "Handwritten", "Comic", "Uniform");
	public static final Setting.Toggle FONT_EVERYWHERE = new Setting.Toggle("Use in the whole game", true);
	public static final Setting.Slider MENU_SIZE = new Setting.Slider("Menu size", 75, 25, 100, 5);

	public static final Module CLICK_BUDDIES = new Module("click_buddies", "Click buddies",
			"Clicks shoot out little buddies", Category.BUDDY, true, CLICK_AMOUNT);
	public static final Module BUDDY_CURSOR = new Module("buddy_cursor", "Buddy cursor",
			"Your mouse pointer is a buddy", Category.BUDDY, true, CURSOR_SIZE) {
		@Override
		public void toggle() {
			super.toggle();
			CursorType.DEFAULT.select();
		}
	};
	public static final Module FONT = new Module("font", "Font",
			"Change how text looks", Category.THEME, true, FONT_STYLE, FONT_EVERYWHERE);
	public static final Module CREAM_MODE = new Module("cream_mode", "Cream mode",
			"A light version of the theme", Category.THEME, false);
	public static final Module ANIMATIONS = new Module("animations", "Animations",
			"Movement in menus and the buddy", Category.THEME, true);
	public static final Module TITLE_SCREEN = new Module("title_screen", "Title screen",
			"Use the buddy's main menu", Category.THEME, true);
	public static final Module THEMED_MENUS = new Module("themed_menus", "Themed menus",
			"Options, multiplayer and the rest", Category.THEME, true);
	/** Off means our screens follow Minecraft's own GUI Scale option. */
	public static final Module AUTO_SCALE = new Module("auto_scale", "Auto scale",
			"Size menus to fit your window", Category.THEME, true, MENU_SIZE);

	public static final List<Module> ALL = List.of(
			new BuddyHud(), CLICK_BUDDIES, BUDDY_CURSOR,
			FONT, CREAM_MODE, ANIMATIONS, TITLE_SCREEN, THEMED_MENUS, AUTO_SCALE);

	private Modules() {
	}
}
