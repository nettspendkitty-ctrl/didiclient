package dev.didiclient.client.module;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.didiclient.client.hud.BuddyHud;
import dev.didiclient.client.hud.TextHud;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Every module in the client. Add new ones here and they show up in the menu by themselves. */
public final class Modules {
	private static final DateTimeFormatter CLOCK_24 = DateTimeFormatter.ofPattern("HH:mm");
	private static final DateTimeFormatter CLOCK_12 = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

	private static final Setting.Toggle HOUR_24 = new Setting.Toggle("24-hour clock", true);
	public static final Setting.Slider PANEL_OPACITY = new Setting.Slider("Panel opacity", 80, 0, 100, 5);
	public static final Setting.Slider CLICK_AMOUNT = new Setting.Slider("Buddies per click", 8, 1, 20, 1);

	public static final Module CREAM_MODE = new Module("cream_mode", "Cream mode",
			"A light version of the theme", Category.THEME, false);
	public static final Module ANIMATIONS = new Module("animations", "Animations",
			"Movement in menus and the buddy", Category.THEME, true);
	public static final Module CLICK_BUDDIES = new Module("click_buddies", "Click buddies",
			"Clicks shoot out little buddies", Category.THEME, true, CLICK_AMOUNT);
	public static final Module BUDDY_CURSOR = new Module("buddy_cursor", "Buddy cursor",
			"Your mouse pointer is a buddy", Category.THEME, true) {
		@Override
		public void toggle() {
			super.toggle();
			CursorType.DEFAULT.select();
		}
	};
	public static final Module TITLE_SCREEN = new Module("title_screen", "Title screen",
			"Use the buddy's main menu", Category.THEME, true);
	public static final Module HUD_PANELS = new Module("hud_panels", "HUD panels",
			"Draw a panel behind HUD text", Category.THEME, true, PANEL_OPACITY);

	public static final List<Module> ALL = List.of(
			new BuddyHud(),
			new TextHud("fps", "FPS", "Frames per second", true, 0, 0,
					mc -> mc.getFps() + " fps"),
			new TextHud("coords", "Coordinates", "Your block position", true, 0, 0.08,
					mc -> mc.player == null ? "0 64 0" : mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ()),
			new TextHud("ping", "Ping", "Delay to the server", false, 0, 0.16, mc -> {
				PlayerInfo info = mc.player == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
				return (info == null ? 0 : info.getLatency()) + " ms";
			}),
			new TextHud("clock", "Clock", "The real-world time", false, 1, 0,
					mc -> LocalTime.now().format(HOUR_24.value ? CLOCK_24 : CLOCK_12), HOUR_24),
			CREAM_MODE, ANIMATIONS, CLICK_BUDDIES, BUDDY_CURSOR, TITLE_SCREEN, HUD_PANELS);

	private Modules() {
	}
}
