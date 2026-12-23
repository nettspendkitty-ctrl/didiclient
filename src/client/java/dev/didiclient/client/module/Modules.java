package dev.didiclient.client.module;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.didiclient.client.gui.CardMenu;
import dev.didiclient.client.gui.Dashboard;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.InventorySkin;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.gui.Palette;
import dev.didiclient.client.hud.BuddyHud;
import dev.didiclient.client.hud.InfoHud;
import dev.didiclient.client.hud.PetHud;
import dev.didiclient.client.looks.CatLayer;
import dev.didiclient.client.looks.Hand;
import dev.didiclient.client.skyblock.Mining;
import dev.didiclient.client.skyblock.Pickaxe;
import dev.didiclient.client.skyblock.Powder;
import dev.didiclient.client.skyblock.SkyBlock;
import java.util.ArrayList;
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

	public static final Setting.Slider CHEST_WIDTH = new Setting.Slider("Line width", 3, 1, 8, 1);
	public static final Setting.Slider LINE_WIDTH = new Setting.Slider("Line width", 2, 1, 8, 1);
	public static final Setting.Slider PET_LAYOUT = pick("Layout", CardMenu.LAYOUTS, 0);
	public static final Setting.Slider PET_CARD_SIZE = percent("Card size", 100, 50, 200);
	public static final Setting.Toggle CARD_KEYS = new Setting.Toggle("Number keys", true);

	public static final Setting.Slider CROSSHAIR_SIZE = percent("Size", 150, 50, 400);
	public static final Setting.Slider SWING = pick("Swing", Hand.SWINGS, 0);
	public static final Setting.Slider SWING_LENGTH = new Setting.Slider("Swing length", 0, 0, 30, 1).label(ticks -> ticks == 0 ? "Auto" : String.valueOf(ticks));
	public static final Setting.Toggle FINISH_SWING = new Setting.Toggle("Finish every swing", false);
	public static final Setting.Toggle SWORD_BLOCK = new Setting.Toggle("Old sword block", true);
	public static final Setting.Toggle NO_EQUIP = new Setting.Toggle("No switch animation", true);
	public static final Setting.Toggle NO_BOW_SWING = new Setting.Toggle("Bows do not swing", true);
	public static final Setting.Toggle EMPTY_HAND = new Setting.Toggle("Empty hand too", false);
	public static final Setting.Slider HAND_SIZE = percent("Size", 100, 20, 200);
	public static final Setting.Slider HAND_X = new Setting.Slider("Left and right", 0, -100, 100, 5);
	public static final Setting.Slider HAND_Y = new Setting.Slider("Up and down", 0, -100, 100, 5);
	public static final Setting.Slider HAND_Z = new Setting.Slider("Closer", 0, -100, 100, 5);
	public static final Setting.Slider HAND_PITCH = new Setting.Slider("Tilt", 0, -180, 180, 5);
	public static final Setting.Slider HAND_YAW = new Setting.Slider("Turn", 0, -180, 180, 5);
	public static final Setting.Slider HAND_ROLL = new Setting.Slider("Roll", 0, -180, 180, 5);
	public static final Setting.Slider EARS = pick("Ears", CatLayer.EARS, 1);
	public static final Setting.Slider TAIL = pick("Tail", CatLayer.TAILS, 1);
	public static final Setting.Toggle WHISKERS = new Setting.Toggle("Whiskers", true);
	public static final Setting.Toggle AFK_POSE = new Setting.Toggle("Sit when you are away", true);
	public static final Setting.Slider AFK_DELAY = new Setting.Slider("After seconds", 30, 5, 300, 5).when(() -> AFK_POSE.value);

	public static final Module PICKAXE = new InfoHud("pickaxe", "Pickaxe ability", "When you can use it again",
			() -> SkyBlock.present() && !Pickaxe.ability().isEmpty(),
			() -> List.of(line(Pickaxe.ability(), Pickaxe.state())),
			List.of(line("Pickaxe ability", "Ready")));
	public static final Module POWDER = new InfoHud("powder", "Powder", "What your chests gave you",
			() -> SkyBlock.present() && Powder.any(),
			() -> {
				var lines = new ArrayList<InfoHud.Line>();
				lines.add(line("Powder", ""));
				lines.add(line("Gemstone", rate(Powder.GEMSTONE.total(), Powder.GEMSTONE.perHour())));
				lines.add(line("Mithril", rate(Powder.MITHRIL.total(), Powder.MITHRIL.perHour())));
				lines.add(line("Chests", String.valueOf(Powder.chests())));
				if (Powder.doubled() > 0) lines.add(line("Double powder", SkyBlock.time(Powder.doubled())));
				return lines;
			},
			List.of(line("Powder", ""), line("Gemstone", "12.5K, 45.0K/h"), line("Mithril", "8.2K, 30.0K/h"), line("Chests", "14")));
	public static final Module MINING = new InfoHud("mining", "Mining", "Blocks and items per hour",
			() -> SkyBlock.present() && Mining.any(),
			() -> {
				var lines = new ArrayList<InfoHud.Line>();
				lines.add(line(Mining.material(), ""));
				lines.add(line("Blocks", rate(Mining.blocks(), Mining.blocksPerHour())));
				if (!Double.isNaN(Mining.collected())) lines.add(line("Collection", Dashboard.number(Mining.collected())));
				if (Mining.yield() > 0) lines.add(line("Items", Dashboard.number(Mining.itemsPerHour()) + "/h"));
				return lines;
			},
			List.of(line("Mithril", ""), line("Blocks", "640, 5.2K/h"), line("Collection", "1.25M")));
	public static final Module CHESTS = new Module("powder_chests", "Powder chests",
			"Boxes, timers and where to look", Category.SKYBLOCK, true, CHEST_WIDTH);
	public static final Module MINING_SPREAD = new Module("mining_spread", "Mining spread",
			"Boxes on the same blocks nearby", Category.SKYBLOCK, true, LINE_WIDTH);
	public static final Module PET_MENU = new Module("pet_menu", "Pet menu",
			"Your pets as cards", Category.SKYBLOCK, true, PET_LAYOUT, PET_CARD_SIZE, CARD_KEYS);
	public static final Module LOADOUT_MENU = new Module("loadout_menu", "Loadout menu",
			"Your loadouts as cards", Category.SKYBLOCK, true);

	public static final Module CROSSHAIR = new Module("crosshair", "Crosshair",
			"Make it bigger or smaller", Category.LOOKS, false, CROSSHAIR_SIZE);
	public static final Module HAND = new Module("hand", "Hand",
			"How you hold and swing things", Category.LOOKS, false, SWING, SWING_LENGTH, FINISH_SWING, SWORD_BLOCK, NO_EQUIP,
			NO_BOW_SWING, HAND_SIZE, HAND_X, HAND_Y, HAND_Z, HAND_PITCH, HAND_YAW, HAND_ROLL, EMPTY_HAND);
	public static final Module CAT = new Module("cat", "Cat parts",
			"Ears and a tail only you can see", Category.LOOKS, false, EARS, TAIL, WHISKERS, AFK_POSE, AFK_DELAY);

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
			PICKAXE, POWDER, MINING, new PetHud(), CHESTS, MINING_SPREAD, PET_MENU, LOADOUT_MENU,
			new BuddyHud(), CLICK_BUDDIES, BUDDY_CURSOR,
			INVENTORY, HOTBAR, HEARTS, FOOD, XP_BAR,
			CROSSHAIR, HAND, CAT,
			COLORS, CREAM_MODE, SIZES, DROPDOWN, ANIMATIONS, ANIMATED_TEXT, TITLE_SCREEN, THEMED_MENUS);

	private Modules() {
	}

	private static Setting.Slider size(String name, IntSupplier limit) {
		return new Setting.Slider(name, 0, 0, 4, 1).limit(limit).label(size -> size == 0 ? "Auto" : String.valueOf(size));
	}

	/** One of a few words. */
	private static Setting.Slider pick(String name, List<String> options, int first) {
		return new Setting.Slider(name, first, 0, options.size() - 1, 1).label(options::get);
	}

	private static Setting.Slider percent(String name, int value, int min, int max) {
		return new Setting.Slider(name, value, min, max, 10).label(size -> size + "%");
	}

	private static InfoHud.Line line(String name, String value) {
		return new InfoHud.Line(name, value);
	}

	private static String rate(double total, double perHour) {
		return Dashboard.number(total) + (Double.isNaN(perHour) ? "" : ", " + Dashboard.number(perHour) + "/h");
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
