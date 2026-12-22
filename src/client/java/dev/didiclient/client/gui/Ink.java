package dev.didiclient.client.gui;

import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;

/**
 * Minecraft writes most of its text in white and other light colours. In cream mode this makes them dark,
 * but only on screens where we really drew a cream background, so text over the world stays white.
 */
public final class Ink {
	private static boolean allowed;
	private static boolean dark;

	private Ink() {
	}

	public static void screenStarted(Screen screen) {
		// Chat sits right on top of the world. Our own screens pick their colours themselves.
		allowed = Modules.CREAM_MODE.enabled() && Modules.THEMED_MENUS.enabled()
				&& !(screen instanceof ChatScreen) && !screen.getClass().getPackageName().startsWith("dev.didiclient");
		dark = false;
	}

	public static void screenStopped() {
		allowed = false;
		dark = false;
	}

	/** Called when a themed background is drawn. Everything after it in this frame is on cream. */
	static void onCream() {
		dark = allowed;
	}

	/** Something dark was drawn on top, and the text after it belongs to that. */
	static void offCream() {
		dark = false;
	}

	/** Item counts lie on top of items, so those keep their white text. Returns what to restore afterwards. */
	public static boolean pause() {
		boolean before = dark;
		dark = false;
		return before;
	}

	public static void resume(boolean before) {
		dark = before;
	}

	/** Whether we are drawing on a cream background right now. */
	public static boolean dark() {
		return dark;
	}

	/** A colour that can be read on cream, as close as possible to the original. */
	public static int color(int color) {
		int red = color >> 16 & 0xFF;
		int green = color >> 8 & 0xFF;
		int blue = color & 0xFF;
		float light = (red * 0.299f + green * 0.587f + blue * 0.114f) / 255;
		boolean grey = Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)) < 40;

		if (grey) {
			if (light < 0.42f) return color;
			// White becomes black, and the greys for hints and switched off buttons stay weaker than that.
			return color & 0xFF000000 | Theme.mix(Theme.INK, 0xFFFAF9F5, Math.min(0.38f, (1 - light) * 0.9f)) & 0xFFFFFF;
		}

		if (light < 0.36f) return color;
		float scale = 0.36f / light;
		return color & 0xFF000000 | Math.round(red * scale) << 16 | Math.round(green * scale) << 8 | Math.round(blue * scale);
	}

	/** Parts of a text can have their own colour. */
	public static FormattedCharSequence text(FormattedCharSequence text) {
		return sink -> {
			// Letters next to each other nearly always share a style.
			Style[] last = new Style[2];

			return text.accept((index, style, letter) -> {
				if (style != last[0]) {
					TextColor color = style.getColor();
					last[0] = style;
					last[1] = color == null ? style : style.withColor(color(color.getValue()));
				}

				return sink.accept(index, last[1], letter);
			});
		};
	}
}
