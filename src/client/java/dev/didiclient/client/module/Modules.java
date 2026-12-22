package dev.didiclient.client.module;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.InventorySkin;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.gui.Palette;
import dev.didiclient.client.hud.BuddyHud;
import java.util.List;
import java.util.function.IntSupplier;

/** Every module in the client. Add new ones here and they show up in the menu by themselves. */
public final class Modules {
	public static final Setting.Slider CLICK_AMOUNT = new Setting.Slider("Buddies per click", 8, 1, 20, 1);
	/** 2 is the normal size, like the cursor's. */
	public static final Setting.Slider CLICK_SIZE = new Setting.Slider("Buddy size", 2, 1, 8, 1);
	/** 2 suits the window; every step is one more real pixel per buddy pixel, which keeps it sharp. */
	public static final Setting.Slider CURSOR_SIZE = new Setting.Slider("Cursor size", 2, 1, 8, 1);
	public static final Setting.Toggle INVENTORY_BUDDY = new Setting.Toggle("Buddy on the border", true);
	public static final Setting.Toggle BUDDY_HEARTS = new Setting.Toggle("Hearts have faces", true);
	/** Like Minecraft's GUI Scale: 1 to 4, or 0 for auto. */
	public static final Setting.Slider MAIN_SIZE = size("Main menu", DidiTitleScreen::sizeLimit);
	public static final Setting.Slider MENU_SIZE = size("Mod menu", MenuScreen::sizeLimit);
	private static final Setting.Slider COLOR = new Setting.Slider("Color", 200, 0, 360, 5).when(Modules::customColor);
	private static final Setting.Slider STRENGTH = new Setting.Slider("Strength", 65, 0, 100, 5).when(Modules::customColor);
	private static final Setting.Slider BRIGHTNESS = new Setting.Slider("Brightness", 40, 0, 100, 5).when(Modules::customColor);
	private static final Setting.Swatches.Swatch CUSTOM = new Setting.Swatches.Swatch("Custom",
			() -> Palette.custom(COLOR.get(), STRENGTH.get(), BRIGHTNESS.get()).accent());
	public static final Setting.Swatches THEME = new Setting.Swatches("Theme",
			swatch("Claude", 0xFFD97757), swatch("Rose", 0xFFE5809F), swatch("Gold", 0xFFDDAE4B), swatch("Forest", 0xFF6DB07A),
			swatch("Ocean", 0xFF55A3DB), swatch("Grape", 0xFFA98BE3), swatch("Stone", 0xFFA3A3A3), CUSTOM);

	public static final Module CLICK_BUDDIES = new Module("click_buddies", "Click buddies",
			"Clicks shoot out little buddies", Category.BUDDY, true, CLICK_AMOUNT, CLICK_SIZE);
	public static final Module BUDDY_CURSOR = new Module("buddy_cursor", "Buddy cursor",
			"Your mouse pointer is a buddy", Category.BUDDY, true, CURSOR_SIZE) {
		@Override
		public void toggle() {
			super.toggle();
			CursorType.DEFAULT.select();
		}
	};
	public static final Module INVENTORY = new Module("inventory", "Inventory",
			"Theme for inventories and chests", Category.GAME, true, INVENTORY_BUDDY);
	public static final Module HOTBAR = new Module("hotbar", "Hotbar",
			"A buddy carries the slot you picked", Category.GAME, true);
	public static final Module HEARTS = new Module("hearts", "Hearts",
			"Your health in the theme", Category.GAME, true, BUDDY_HEARTS);
	public static final Module FOOD = new Module("food", "Food and armor",
			"Cookies and little vests", Category.GAME, true);
	public static final Module XP_BAR = new Module("xp_bar", "XP bar",
			"A buddy walks as you level up", Category.GAME, true);
	public static final Module CREAM_MODE = new Module("cream_mode", "Cream mode",
			"Makes the whole game light", Category.THEME, false) {
		@Override
		public void toggle() {
			super.toggle();
			InventorySkin.prepare();
		}
	};
	public static final Module ANIMATIONS = new Module("animations", "Animations",
			"Movement in menus and the buddy", Category.THEME, true);
	public static final Module ANIMATED_TEXT = new Module("animated_text", "Animated text",
			"A wave runs through the letters", Category.THEME, true);
	public static final Module TITLE_SCREEN = new Module("title_screen", "Title screen",
			"Use the buddy's main menu", Category.THEME, true);
	public static final Module THEMED_MENUS = new Module("themed_menus", "Themed menus",
			"Options, multiplayer and the rest", Category.THEME, true);
	public static final Module COLORS = Module.settings("colors", "Color theme",
			"Pick one or mix your own", Category.THEME, THEME, COLOR, STRENGTH, BRIGHTNESS);
	public static final Module SIZES = Module.settings("sizes", "Sizes",
			"Like GUI Scale, from 1 to 4", Category.THEME, MAIN_SIZE, MENU_SIZE);
	public static final Module DROPDOWN = new Module("dropdown", "Dropdown menu",
			"This menu as panels you can drag", Category.THEME, false);

	public static final List<Module> ALL = List.of(
			new BuddyHud(), CLICK_BUDDIES, BUDDY_CURSOR,
			INVENTORY, HOTBAR, HEARTS, FOOD, XP_BAR,
			COLORS, CREAM_MODE, SIZES, DROPDOWN, ANIMATIONS, ANIMATED_TEXT, TITLE_SCREEN, THEMED_MENUS);

	private Modules() {
	}

	private static Setting.Slider size(String name, IntSupplier limit) {
		return new Setting.Slider(name, 0, 0, 4, 1).limit(limit).label(size -> size == 0 ? "Auto" : String.valueOf(size));
	}

	private static Setting.Swatches.Swatch swatch(String name, int color) {
		return new Setting.Swatches.Swatch(name, () -> color);
	}

	private static boolean customColor() {
		return THEME.get() == CUSTOM;
	}

	/** The colours of the theme that is picked right now. */
	public static Palette palette() {
		return customColor() ? Palette.custom(COLOR.get(), STRENGTH.get(), BRIGHTNESS.get()) : Palette.of(THEME.get().color().getAsInt());
	}
}
