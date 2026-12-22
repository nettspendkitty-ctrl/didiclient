package dev.didiclient.client.gui;

import dev.didiclient.client.DidiClient;
import dev.didiclient.client.module.Modules;
import java.util.Locale;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/** The font picked in the menu. The files are in assets/didiclient/font. */
public final class Fonts {
	/** Kept between calls, since this is asked for every letter drawn. */
	private static volatile Picked last = new Picked("Minecraft", FontDescription.DEFAULT);

	private Fonts() {
	}

	/** The font for our own screens. */
	public static FontDescription current() {
		if (!Modules.FONT.enabled()) return FontDescription.DEFAULT;
		String style = Modules.FONT_STYLE.get();
		Picked picked = last;
		if (!picked.style.equals(style)) last = picked = new Picked(style, load(style));
		return picked.font;
	}

	/** Swaps the game's normal font. Special ones, such as the enchanting table's, are left alone. */
	public static FontDescription replace(FontDescription font) {
		return Modules.FONT_EVERYWHERE.value && FontDescription.DEFAULT.equals(font) ? current() : font;
	}

	private static FontDescription load(String style) {
		return switch (style) {
			case "Minecraft" -> FontDescription.DEFAULT;
			case "Uniform" -> new FontDescription.Resource(Identifier.withDefaultNamespace("uniform"));
			default -> new FontDescription.Resource(DidiClient.id(style.toLowerCase(Locale.ROOT)));
		};
	}

	private record Picked(String style, FontDescription font) {
	}
}
