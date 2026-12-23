package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.didiclient.client.DidiClient;
import dev.didiclient.client.module.Modules;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Repaints Minecraft's own inventory pictures. They all use the same few greys, so every container can have
 * a view behind it and floating slots while each slot stays exactly where it was.
 */
public final class InventorySkin {
	private static final String ADVANCEMENTS = "textures/gui/advancements/window.png";
	private static final int VANILLA_LABEL = 0xFF404040;
	private static final int PANEL = 0xC6C6C6;
	private static final int SLOT = 0xFF8B8B8B;
	private static final int SLOT_SHADOW = 0xFF373737;
	/** The crafter's slots have an extra bevel. */
	private static final int CRAFTER_LIGHT = 0xFFADADAD;
	private static final int CRAFTER_DARK = 0xFF737373;

	/** The greys in the pictures: outline, slot shadow, panel shadow, slot, panel, highlight. */
	private static final int[] GREYS = {0x00, 0x37, 0x55, 0x8B, 0xC6, 0xFF};
	private static final int[] DARK = {0x171312, 0x1F1815, 0x241A17, 0x9C6B55, 0x2A1F1B, 0x5A3A2E};
	private static final int[] CREAM = {0x1F1E1D, 0xB98A72, 0xE9C9B5, 0xC98564, 0xFFF6EC, 0xFFFFFF};

	/** Our picture for each of Minecraft's. */
	private static final Map<Identifier, Identifier> DARK_IDS = new HashMap<>();
	private static final Map<Identifier, Identifier> CREAM_IDS = new HashMap<>();
	private static final Map<Identifier, Identifier> SPRITE_FILES = new HashMap<>();
	private static Art.Sprite highlight;
	/** The screen that has one of our backgrounds, and so needs our label colour. */
	private static Screen skinned;

	/** How much of the walk goes into turning at each corner. */
	private static final int CORNER = 14;
	private static Screen buddyScreen;
	private static long buddyOpened;
	private static long buddyMoved; // In nanoseconds, for smooth steps at any frame rate.
	private static float buddyWalked;

	private InventorySkin() {
	}

	/** Whether this screen is being drawn on one of our backgrounds. */
	public static boolean skinned(Screen screen) {
		return Modules.INVENTORY.enabled() && screen != null && screen == skinned;
	}

	public static boolean texture(GuiGraphicsExtractor g, Identifier id, int x, int y, float u, float v, int w, int h,
			int regionW, int regionH, int textureW, int textureH, int color) {
		// Cards need no chest behind them.
		if (CardMenu.active(Minecraft.getInstance().gui.screen()) && id.getPath().startsWith("textures/gui/container/")) {
			skinned = Minecraft.getInstance().gui.screen();
			return true;
		}

		if (!Modules.INVENTORY.enabled() || !id.getNamespace().equals("minecraft") || !isBackground(id.getPath())) return false;
		Art.Picture picture = picture(id);
		if (picture == null) return false;
		skinned = Minecraft.getInstance().gui.screen();
		// Advancements write on plates of their own, which stay the way they are.
		if (!id.getPath().equals(ADVANCEMENTS)) Ink.onCream();

		// The panel itself is see-through, so the sunset goes behind it first.
		if (skinned instanceof ContainerPanel panel && x == panel.didiclient$left() && y == panel.didiclient$top() && v == 0) {
			Sunset.panel(g, x, y, panel.didiclient$width(), panel.didiclient$height());
		}

		g.blit(RenderPipelines.GUI_TEXTURED, picture.id(), x, y, u, v, w, h, regionW, regionH, textureW, textureH, color);
		return true;
	}

	private static boolean isBackground(String path) {
		return path.startsWith("textures/gui/container/") && !path.endsWith("/gamemode_switcher.png")
				|| path.equals("textures/gui/recipe_book.png") || path.equals(ADVANCEMENTS);
	}

	public static boolean sprite(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int color) {
		if (!handles(id)) return false;
		float alpha = (color >>> 24) / 255f;

		switch (id.getPath()) {
			case "container/slot_highlight_back" -> { }
			// Eight pixels wider than the item it surrounds.
			case "container/slot_highlight_front" -> {
				if (highlight == null) highlight = Art.sprite(18, 18, InventorySkin::highlight);
				highlight.draw(g, x + 3, y + 3, Art.tint(alpha));
			}
			case "container/inventory/effect_background" -> VanillaSkin.framed(g, x, y, w, h, VanillaSkin.inside(), VanillaSkin.track(), alpha);
			case "container/inventory/effect_background_ambient" -> VanillaSkin.framed(g, x, y, w, h, VanillaSkin.inside(), Theme.accent(), alpha);
			case "recipe_book/overlay_recipe" -> VanillaSkin.framed(g, x, y, w, h, Theme.background(), Theme.accent(), alpha);
			default -> {
				Art.Picture picture = picture(spriteFile(id));
				if (picture == null) return false;
				g.blit(RenderPipelines.GUI_TEXTURED, picture.id(), x, y, 0, 0, w, h, picture.width(), picture.height(),
						picture.width(), picture.height(), color);
			}
		}

		return true;
	}

	/** Part of a sprite, such as a progress arrow that is still filling up. */
	public static boolean spritePart(GuiGraphicsExtractor g, Identifier id, int spriteW, int spriteH, int u, int v,
			int x, int y, int w, int h, int color) {
		if (!handles(id)) return false;
		Art.Picture picture = picture(spriteFile(id));
		if (picture == null) return false;
		g.blit(RenderPipelines.GUI_TEXTURED, picture.id(), x, y, u, v, w, h, w, h, spriteW, spriteH, color);
		return true;
	}

	private static void highlight(Art.Canvas c) {
		c.box(0, 0, 18, 18, 2, Theme.accent());
		c.box(1, 1, 16, 16, 1, 0);
		c.box(1, 1, 16, 16, 1, Theme.tone(0x50EB9A7C));
		int corner = Theme.tone(0xFFFFD9C4);
		// Brighter corners, like a viewfinder.
		for (int i = 2; i < 6; i++) {
			for (int far : new int[] {0, 17}) {
				c.set(i, far, corner);
				c.set(17 - i, far, corner);
				c.set(far, i, corner);
				c.set(far, 17 - i, corner);
			}
		}
	}

	private static Identifier spriteFile(Identifier sprite) {
		return SPRITE_FILES.computeIfAbsent(sprite, id -> id.withPath(path -> "textures/gui/sprites/" + path + ".png"));
	}

	private static boolean handles(Identifier id) {
		return Modules.INVENTORY.enabled() && id.getNamespace().equals("minecraft") && handles(id.getPath());
	}

	private static boolean handles(String path) {
		if (path.startsWith("recipe_book/") || path.startsWith("advancements/tab_")) return true;
		// Bundles are drawn in tooltips, and the rest here are pictures of things rather than parts of the panel.
		return path.startsWith("container/") && !path.startsWith("container/bundle/") && !path.startsWith("container/slot/")
				&& !path.contains("experience_bar") && !path.startsWith("container/enchanting_table/level_");
	}

	/** Grey labels would vanish on the dark panel. */
	public static int label(int color) {
		if (color != VANILLA_LABEL || !skinned(Minecraft.getInstance().gui.screen())) return color;
		return Modules.CREAM_MODE.enabled() ? Theme.INK : 0xFFE3E0D3;
	}

	/** A friend who climbs onto the panel and then walks laps around its border, feet always on the edge. */
	public static void buddy(GuiGraphicsExtractor g, Screen screen, int left, int top, int width, int height) {
		if (!skinned(screen) || !Modules.INVENTORY_BUDDY.value) return;
		// Smaller where the big one would walk off the screen, such as around a double chest.
		int room = Math.min(top, g.guiHeight() - top - height);
		int scale = room >= Buddy.HEIGHT * 2 ? 2 : 1;
		long now = Util.getNanos();

		if (screen != buddyScreen) {
			buddyScreen = screen;
			buddyOpened = Util.getMillis();
			buddyMoved = now;
			buddyWalked = width * 0.75f;
		}

		float climbed = Anim.progress(buddyOpened, 80, 260);
		boolean walking = Modules.ANIMATIONS.enabled() && climbed == 1;
		if (walking) buddyWalked += Math.min(0.1f, (now - buddyMoved) / 1e9f) * 45;
		buddyMoved = now;

		// Clockwise from the top left. At each corner he turns on the spot, which counts as a bit more path.
		float at = buddyWalked % ((width + height + CORNER * 2) * 2);
		int side = 0;

		while (at >= (side % 2 == 0 ? width : height) + CORNER) {
			at -= (side % 2 == 0 ? width : height) + CORNER;
			side++;
		}

		int length = side % 2 == 0 ? width : height;
		float along = Math.min(at, length);
		float turn = Math.max(0, at - length) / CORNER;
		float x = switch (side) {
			case 0 -> left + along;
			case 1 -> left + width;
			case 2 -> left + width - along;
			default -> left;
		};
		float y = switch (side) {
			case 0 -> top;
			case 1 -> top + along;
			case 2 -> top + height;
			default -> top + height - along;
		};

		boolean climbing = climbed < 1;
		if (climbing) g.enableScissor(left, 0, left + width, top);
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().rotate((side + turn) * (float) (Math.PI / 2));
		int sunk = Math.round(Buddy.HEIGHT * scale * (1 - Anim.easeOut(climbed)));
		Buddy.draw(g, -Buddy.WIDTH * scale / 2, -Buddy.HEIGHT * scale + sunk, scale, walking);
		g.pose().popMatrix();
		if (climbing) g.disableScissor();
	}

	/** Our version of a vanilla picture. Null if there is none. */
	private static Art.Picture picture(Identifier vanilla) {
		boolean cream = Modules.CREAM_MODE.enabled();
		Identifier id = (cream ? CREAM_IDS : DARK_IDS).computeIfAbsent(vanilla, _ -> id(vanilla, cream));
		return Art.picture(id, () -> load(vanilla, Theme.palette(), cream));
	}

	private static Identifier id(Identifier vanilla, boolean cream) {
		return DidiClient.id("skin/" + (cream ? "cream/" : "dark/") + vanilla.getPath());
	}

	/** Repaints everything in the background, so the first time you open a chest is as smooth as the second. */
	public static void prepare() {
		boolean cream = Modules.CREAM_MODE.enabled();
		if (!Modules.INVENTORY.enabled()) return;
		Palette palette = Theme.palette();
		var files = Minecraft.getInstance().getVanillaPackResources().asResourceManager();

		files.listResources("textures/gui", file -> file.getPath().endsWith(".png") && themed(file.getPath())).keySet()
				.forEach(file -> Art.prepare(id(file, cream), () -> load(file, palette, cream)));
		// The sizes of the inventory, chests and most other panels.
		for (int height : new int[] {166, 168, 222}) Sunset.prepare(176, height, cream);
	}

	private static boolean themed(String file) {
		String sprites = "textures/gui/sprites/";
		return file.startsWith(sprites) ? handles(file.substring(sprites.length())) : isBackground(file);
	}

	private static NativeImage load(Identifier vanilla, Palette theme, boolean cream) {
		// Straight from the game's own files, because a texture pack's picture may not use these greys.
		var file = Minecraft.getInstance().getVanillaPackResources().asResourceManager().getResource(vanilla);
		if (file.isEmpty()) return null;

		try (var stream = file.get().open()) {
			NativeImage image = NativeImage.read(stream);
			recolour(image, vanilla.getPath(), theme, cream);
			return image;
		} catch (IOException e) {
			DidiClient.LOGGER.warn("Could not theme {}", vanilla, e);
			return null;
		}
	}

	private static void recolour(NativeImage image, String path, Palette theme, boolean cream) {
		int[] palette = (cream ? CREAM : DARK).clone();
		boolean container = path.startsWith("textures/gui/container/");
		boolean arrow = path.endsWith("burn_progress.png") || path.endsWith("brew_progress.png");
		// Drawn over the dusk, so their own piece of panel has to go.
		boolean clear = arrow || path.endsWith("/bubbles.png") || path.endsWith("/error.png")
				|| path.endsWith("/out_of_stock.png") || path.endsWith("/lit_progress.png");
		// Arrows fill up in orange.
		if (arrow) palette[5] = Theme.ACCENT & 0xFFFFFF;
		// The tab in front joins the panel: the sky at the top, the hills at the bottom.
		if (path.contains("tab_bottom_selected")) palette[4] = cream ? 0xE5AE94 : 0x3A2219;
		boolean tab = path.contains("/tab_") && !container || path.endsWith("recipe_book/tab.png");
		if (tab) palette[3] = cream ? 0xDEDACD : 0x1A1918;
		else if (!container) palette[3] = cream ? 0xE3C3B1 : 0x3A3834;
		if (cream && !container) palette[1] = 0xEBD5C8;
		if (cream && container) palette[0] = 0xE9C9B5;
		if (cream && path.endsWith("/beacon.png")) palette[1] = 0xF9E9DE;
		// Dark olive fields with light text on them. In cream mode that text turns dark.
		boolean fields = cream && (path.contains("enchant") || path.endsWith("/loom.png") || path.endsWith("/stonecutter.png") || path.contains("anvil/text_field"));
		palette = theme.tone(palette);
		int[] field = theme.tone(0xF0DACC, 0xFFF3EA);
		int[] frame = theme.tone(Theme.ACCENT_LIGHT, Theme.ACCENT, 0xB85C3F);
		boolean orange = path.endsWith("/scroller.png");

		int width = image.getWidth();
		int height = image.getHeight();
		int[] before = image.getPixels();
		int[] after = new int[before.length];

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int pixel = before[y * width + x];
				if (pixel >>> 24 == 0) continue;
				int rgb = pixel & 0xFFFFFF;

				if (rgb == PANEL && (clear || container && !nearEdge(before, width, height, x, y, 3))) continue;
				if (fields && isOlive(rgb)) {
					after[y * width + x] = 0xFF000000 | Theme.mix(field[0], field[1], (rgb >> 8 & 0xFF) / 180f) & 0xFFFFFF;
					continue;
				}

				if (rgb == 0 && nearEdge(before, width, height, x, y, 1)) rgb = frame[edge(before, width, height, x, y)];
				else rgb = recolour(rgb, palette, frame[0], orange);
				after[y * width + x] = pixel & 0xFF000000 | rgb & 0xFFFFFF;
			}
		}

		if (container || path.endsWith("/slot.png") || path.endsWith("chest_slots.png")) slots(before, after, width, height, theme, cream);

		for (int i = 0; i < after.length; i++) {
			image.setPixel(i % width, i / width, after[i]);
		}
	}

	private static boolean isOlive(int rgb) {
		int red = rgb >> 16 & 0xFF;
		int green = rgb >> 8 & 0xFF;
		int blue = rgb & 0xFF;
		return red >= green && green > blue && red - blue > 12 && red - blue < 50 && red < 0xB4;
	}

	/** The frame is lit from above: 0 for the light side, 2 for the dark one. */
	private static int edge(int[] pixels, int width, int height, int x, int y) {
		if (y == 0 || pixels[(y - 1) * width + x] >>> 24 == 0) return 0;
		if (y == height - 1 || pixels[(y + 1) * width + x] >>> 24 == 0) return 2;
		return 1;
	}

	private static boolean isSlotShadow(int pixel) {
		return pixel == SLOT_SHADOW || pixel == SLOT_SHADOW + 0x010101;
	}

	/** Finds the slots by their dark top and left sides, and turns each into a tile that floats over the view. */
	private static void slots(int[] before, int[] after, int width, int height, Palette theme, boolean cream) {
		int tile = theme.tone(cream ? 0xC0D9A58C : 0xD8171210);
		int shine = theme.tone(cream ? 0xFFB87A5D : 0xFF6B4334);

		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				// Only from a corner, not from halfway along a side.
				if (x > 0 && isSlotShadow(before[y * width + x - 1]) || y > 0 && isSlotShadow(before[(y - 1) * width + x])) continue;
				int w = 0;
				int h = 0;
				while (x + w < width && isSlotShadow(before[y * width + x + w])) w++;
				while (y + h < height && isSlotShadow(before[(y + h) * width + x])) h++;
				// The brewing stand's pipes run into its slots and leave a gap in one side.
				if (w > 0 && h > 0 && Math.max(w, h) == 17) w = h = 17;
				if (w < 12 || h < 12 || x + w >= width || y + h >= height || before[(y + h) * width + x + w] != 0xFFFFFFFF) continue;

				for (int dy = 0; dy <= h; dy++) {
					for (int dx = 0; dx <= w; dx++) {
						int i = (y + dy) * width + x + dx;
						boolean corner = (dx <= 1 || dx >= w - 1) && (dy <= 1 || dy >= h - 1);
						if (corner || dx == 0 || dy == 0 || dx == w || dy == h) after[i] = 0;
						else if (before[i] == SLOT || before[i] == CRAFTER_LIGHT || before[i] == CRAFTER_DARK) after[i] = dy == h - 1 ? shine : tile;
					}
				}

				x += w;
			}
		}
	}

	private static int recolour(int rgb, int[] palette, int highlight, boolean orange) {
		int red = rgb >> 16 & 0xFF;
		int green = rgb >> 8 & 0xFF;
		int blue = rgb & 0xFF;
		int light = Math.max(red, Math.max(green, blue));
		int spread = light - Math.min(red, Math.min(green, blue));

		if (orange || spread > 12 && blue > green + 12) {
			// Minecraft highlights things in blue and pink. Here that is the colour of the theme.
			float amount = light / 255f;
			return Theme.mix(0xFF000000, highlight, amount) & 0xFFFFFF;
		}

		if (spread > 12) return rgb;

		for (int i = 1; i < GREYS.length; i++) {
			if (light <= GREYS[i]) {
				return Theme.mix(palette[i - 1], palette[i], (light - GREYS[i - 1]) / (float) (GREYS[i] - GREYS[i - 1]));
			}
		}

		return rgb;
	}

	/** Whether the picture ends, or turns transparent, within this many pixels. */
	private static boolean nearEdge(int[] pixels, int width, int height, int x, int y, int distance) {
		for (int ny = y - distance; ny <= y + distance; ny++) {
			for (int nx = x - distance; nx <= x + distance; nx++) {
				if (nx < 0 || ny < 0 || nx >= width || ny >= height || pixels[ny * width + nx] >>> 24 == 0) return true;
			}
		}

		return false;
	}
}
