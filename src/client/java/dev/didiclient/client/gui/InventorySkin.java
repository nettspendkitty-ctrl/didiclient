package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.didiclient.client.DidiClient;
import dev.didiclient.client.module.Modules;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Recolours Minecraft's own inventory pictures. They are all painted in the same few greys, so swapping
 * those for the palette themes every container while each slot stays exactly where it was.
 */
public final class InventorySkin {
	private static final int VANILLA_LABEL = 0xFF404040;

	/** The greys in the pictures: outline, slot shadow, panel shadow, slot, panel, highlight. */
	private static final int[] GREYS = {0x00, 0x37, 0x55, 0x8B, 0xC6, 0xFF};
	private static final int[] DARK = {0x141413, 0x181716, 0x1F1E1D, 0x3A3834, 0x262624, 0x4A4741};
	private static final int[] CREAM = {0x1F1E1D, 0xA8A498, 0xC9C6BA, 0xCFCBBD, 0xF5F3EC, 0xFFFFFF};

	private static final Map<Identifier, Optional<Picture>> PICTURES = new HashMap<>();
	/** The screen that has one of our backgrounds, and so needs our label colour. */
	private static Screen skinned;

	private record Picture(Identifier id, int width, int height) {
	}

	private InventorySkin() {
	}

	/** Whether this screen is being drawn on one of our backgrounds. */
	public static boolean skinned(Screen screen) {
		return Modules.INVENTORY.enabled() && screen != null && screen == skinned;
	}

	public static boolean texture(GuiGraphicsExtractor g, Identifier id, int x, int y, float u, float v, int w, int h,
			int regionW, int regionH, int textureW, int textureH, int color) {
		if (!Modules.INVENTORY.enabled() || !id.getNamespace().equals("minecraft") || !isBackground(id.getPath())) return false;
		Picture picture = picture(id);
		if (picture == null) return false;
		skinned = Minecraft.getInstance().gui.screen();
		g.blit(RenderPipelines.GUI_TEXTURED, picture.id, x, y, u, v, w, h, regionW, regionH, textureW, textureH, color);
		return true;
	}

	private static boolean isBackground(String path) {
		return path.startsWith("textures/gui/container/") && !path.endsWith("/gamemode_switcher.png")
				|| path.equals("textures/gui/recipe_book.png");
	}

	public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int color) {
		if (!handles(id)) return false;
		float alpha = (color >>> 24) / 255f;

		switch (id.getPath()) {
			case "container/slot_highlight_back" -> { }
			// Eight pixels wider than the item it surrounds.
			case "container/slot_highlight_front" -> {
				Theme.box(g, x + 3, y + 3, w - 6, h - 6, 1, Theme.withAlpha(Theme.ACCENT, alpha * 0.3f));
				g.outline(x + 3, y + 3, w - 6, h - 6, Theme.withAlpha(Theme.ACCENT, alpha));
			}
			// Their text is white, so these stay dark in cream mode.
			case "container/inventory/effect_background" -> VanillaSkin.framed(g, x, y, w, h, Theme.INK, 0xFF55534E, alpha);
			case "container/inventory/effect_background_ambient" -> VanillaSkin.framed(g, x, y, w, h, Theme.INK, Theme.ACCENT, alpha);
			case "recipe_book/overlay_recipe" -> VanillaSkin.framed(g, x, y, w, h, Theme.background(), Theme.ACCENT, alpha);
			default -> {
				Picture picture = picture(id.withPath(path -> "textures/gui/sprites/" + path + ".png"));
				if (picture == null) return false;
				g.blit(RenderPipelines.GUI_TEXTURED, picture.id, x, y, 0, 0, w, h, picture.width, picture.height,
						picture.width, picture.height, color);
			}
		}

		return true;
	}

	/** Part of a sprite, such as a progress arrow that is still filling up. */
	public static boolean spritePart(GuiGraphicsExtractor g, Identifier id, int spriteW, int spriteH, int u, int v,
			int x, int y, int w, int h, int color) {
		if (!handles(id)) return false;
		Picture picture = picture(id.withPath(path -> "textures/gui/sprites/" + path + ".png"));
		if (picture == null) return false;
		g.blit(RenderPipelines.GUI_TEXTURED, picture.id, x, y, u, v, w, h, w, h, spriteW, spriteH, color);
		return true;
	}

	private static boolean handles(Identifier id) {
		if (!Modules.INVENTORY.enabled() || !id.getNamespace().equals("minecraft")) return false;
		String path = id.getPath();
		if (path.startsWith("recipe_book/")) return true;
		// Bundles are drawn in tooltips, and the rest here are pictures of things rather than parts of the panel.
		return path.startsWith("container/") && !path.startsWith("container/bundle/") && !path.startsWith("container/slot/")
				&& !path.contains("experience_bar") && !path.startsWith("container/enchanting_table/level_");
	}

	/** Grey labels would vanish on the dark panel. */
	public static int label(int color) {
		if (color != VANILLA_LABEL || !skinned(Minecraft.getInstance().gui.screen())) return color;
		return Modules.CREAM_MODE.enabled() ? Theme.INK : 0xFFE3E0D3;
	}

	/** A friend on the top edge of the panel. */
	public static void buddy(GuiGraphicsExtractor g, Screen screen, int left, int top, int width, int mouseX, int mouseY) {
		int height = Buddy.HEIGHT * 2;
		if (!skinned(screen) || !Modules.INVENTORY_BUDDY.value || top < height) return;
		Buddy.drawWatching(g, left + width - Buddy.WIDTH * 2 - 10, top - height, 2, mouseX, mouseY);
	}

	/** Our version of a vanilla picture, made the first time it is needed. Null if there is none. */
	private static Picture picture(Identifier vanilla) {
		boolean cream = Modules.CREAM_MODE.enabled();
		Identifier key = DidiClient.id("skin/" + (cream ? "cream/" : "dark/") + vanilla.getPath());
		return PICTURES.computeIfAbsent(key, _ -> Optional.ofNullable(load(vanilla, key, cream))).orElse(null);
	}

	private static Picture load(Identifier vanilla, Identifier key, boolean cream) {
		Minecraft client = Minecraft.getInstance();
		// Straight from the game's own files, because a texture pack's picture may not use these greys.
		var file = client.getVanillaPackResources().asResourceManager().getResource(vanilla);
		if (file.isEmpty()) return null;

		try (var stream = file.get().open()) {
			NativeImage image = NativeImage.read(stream);
			recolour(image, vanilla.getPath(), cream);
			client.getTextureManager().register(key, new DynamicTexture(key::toString, image));
			return new Picture(key, image.getWidth(), image.getHeight());
		} catch (IOException e) {
			DidiClient.LOGGER.warn("Could not theme {}", vanilla, e);
			return null;
		}
	}

	private static void recolour(NativeImage image, String path, boolean cream) {
		int[] palette = (cream ? CREAM : DARK).clone();
		// Tabs at the back are darker than the one in front.
		if (path.contains("tab_") && path.contains("unselected") || path.endsWith("recipe_book/tab.png")) {
			palette[3] = cream ? 0xDEDACD : 0x1A1918;
		}
		// Arrows fill up in orange.
		if (path.endsWith("burn_progress.png") || path.endsWith("brew_progress.png")) palette[5] = Theme.ACCENT & 0xFFFFFF;
		boolean orange = path.endsWith("/scroller.png");

		int width = image.getWidth();
		int height = image.getHeight();
		int[] before = image.getPixels();

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int pixel = before[y * width + x];
				if (pixel >>> 24 == 0) continue;
				int rgb = pixel & 0xFFFFFF;
				if (rgb == 0 && atEdge(before, width, height, x, y)) rgb = Theme.ACCENT;
				else rgb = recolour(rgb, palette, orange);
				image.setPixel(x, y, pixel & 0xFF000000 | rgb & 0xFFFFFF);
			}
		}
	}

	private static int recolour(int rgb, int[] palette, boolean orange) {
		int red = rgb >> 16 & 0xFF;
		int green = rgb >> 8 & 0xFF;
		int blue = rgb & 0xFF;
		int light = Math.max(red, Math.max(green, blue));
		int spread = light - Math.min(red, Math.min(green, blue));

		if (orange || spread > 12 && blue > green + 12) {
			// Minecraft highlights things in blue and pink. Here that is orange.
			float amount = light / 255f;
			return Theme.mix(0xFF000000, Theme.ACCENT_LIGHT, amount) & 0xFFFFFF;
		}

		if (spread > 12) return rgb;

		for (int i = 1; i < GREYS.length; i++) {
			if (light <= GREYS[i]) {
				return Theme.mix(palette[i - 1], palette[i], (light - GREYS[i - 1]) / (float) (GREYS[i] - GREYS[i - 1]));
			}
		}

		return rgb;
	}

	/** Whether a black pixel belongs to the outline around the panel, rather than something inside it. */
	private static boolean atEdge(int[] pixels, int width, int height, int x, int y) {
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int nx = x + dx;
				int ny = y + dy;
				if (nx < 0 || ny < 0 || nx >= width || ny >= height || pixels[ny * width + nx] >>> 24 == 0) return true;
			}
		}

		return false;
	}
}
