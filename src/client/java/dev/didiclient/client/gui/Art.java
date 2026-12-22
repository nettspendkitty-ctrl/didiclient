package dev.didiclient.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.didiclient.client.DidiClient;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Pixel art that is painted once and then drawn as one picture. Minecraft compares every new piece of GUI with the
 * ones before it, so hundreds of little rectangles would cost far more than they look.
 */
public final class Art {
	private static final int SIZE = 512;
	private static final Identifier SHEET = DidiClient.id("art");
	private static final Map<Identifier, CompletableFuture<NativeImage>> PREPARING = new HashMap<>();
	private static final Map<Identifier, Optional<Picture>> READY = new HashMap<>();
	private static final List<Painted> PAINTED = new ArrayList<>();
	private static DynamicTexture sheet;
	private static int nextX;
	private static int nextY;
	private static int rowHeight;

	private Art() {
	}

	record Picture(Identifier id, int width, int height) {
	}

	/** How to paint a sprite again. */
	private record Painted(Sprite sprite, Consumer<Canvas> painter) {
		void paint() {
			Canvas canvas = new Canvas(this.sprite.w, this.sprite.h);
			this.painter.accept(canvas);
			canvas.copyTo(sheet.getPixels(), this.sprite.u, this.sprite.v);
		}
	}

	/** A piece of the shared sheet. */
	public record Sprite(int u, int v, int w, int h) {
		public void draw(GuiGraphicsExtractor g, int x, int y, int color) {
			this.draw(g, x, y, 0, this.w, color);
		}

		/** Only columns {@code from} to {@code to}. */
		void draw(GuiGraphicsExtractor g, int x, int y, int from, int to, int color) {
			if (to <= from) return;
			g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x + from, y, this.u + from, this.v, to - from, this.h, to - from, this.h, SIZE, SIZE, color);
		}

		void drawScaled(GuiGraphicsExtractor g, int x, int y, int scale, int color) {
			g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, y, this.u, this.v, this.w * scale, this.h * scale, this.w, this.h, SIZE, SIZE, color);
		}
	}

	/** The same picture for the dark theme and for cream mode, which fade into each other. */
	record Themed(Sprite dark, Sprite cream) {
		void draw(GuiGraphicsExtractor g, int x, int y, float alpha) {
			float amount = Theme.creamAmount();
			if (amount < 1) this.dark.draw(g, x, y, tint(alpha));
			if (amount > 0) this.cream.draw(g, x, y, tint(alpha * amount));
		}
	}

	interface ThemedPainter {
		void paint(Canvas canvas, boolean cream);
	}

	/** Starts painting a picture in the background, so nobody has to wait for it when a screen opens. */
	static void prepare(Identifier id, Supplier<NativeImage> painter) {
		if (!READY.containsKey(id)) PREPARING.computeIfAbsent(id, _ -> CompletableFuture.supplyAsync(painter, Util.backgroundExecutor()));
	}

	/** A picture of its own, made the first time it is needed. Null if there is none. */
	static Picture picture(Identifier id, Supplier<NativeImage> painter) {
		return READY.computeIfAbsent(id, _ -> {
			var prepared = PREPARING.remove(id);
			NativeImage image = prepared == null ? painter.get() : prepared.join();
			if (image == null) return Optional.empty();
			Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
			return Optional.of(new Picture(id, image.getWidth(), image.getHeight()));
		}).orElse(null);
	}

	/** The theme's colours have changed. Sprites keep their place on the sheet, and pictures are made again when needed. */
	static void repaint() {
		PREPARING.values().forEach(prepared -> prepared.thenAccept(image -> {
			if (image != null) image.close();
		}));
		PREPARING.clear();
		READY.values().forEach(picture -> picture.ifPresent(made -> Minecraft.getInstance().getTextureManager().release(made.id())));
		READY.clear();
		if (sheet == null) return;
		PAINTED.forEach(Painted::paint);
		sheet.upload();
	}

	static int tint(float alpha) {
		return Theme.withAlpha(0xFFFFFF, alpha);
	}

	static Themed themed(int w, int h, ThemedPainter painter) {
		return new Themed(sprite(w, h, canvas -> painter.paint(canvas, false)), sprite(w, h, canvas -> painter.paint(canvas, true)));
	}

	/** Paints a new sprite. Keep the result: this is far too slow to do every frame. */
	static Sprite sprite(int w, int h, Consumer<Canvas> painter) {
		if (sheet == null) {
			sheet = new DynamicTexture("didiclient art", SIZE, SIZE, true);
			Minecraft.getInstance().getTextureManager().register(SHEET, sheet);
		}

		if (nextX + w > SIZE) {
			nextX = 0;
			nextY += rowHeight + 1;
			rowHeight = 0;
		}

		if (nextY + h > SIZE) throw new IllegalStateException("The art sheet is full");
		Sprite sprite = new Sprite(nextX, nextY, w, h);
		Painted painted = new Painted(sprite, painter);
		painted.paint();
		PAINTED.add(painted);
		sheet.upload();
		nextX += w + 1;
		rowHeight = Math.max(rowHeight, h);
		return sprite;
	}

	/** Pixels to paint on. Colours are ARGB, see-through ones tint what is under them, and edges clip. */
	static final class Canvas {
		final int w;
		final int h;
		final int[] pixels;

		Canvas(int w, int h) {
			this.w = w;
			this.h = h;
			this.pixels = new int[w * h];
		}

		void set(int x, int y, int color) {
			if (x < 0 || y < 0 || x >= this.w || y >= this.h) return;
			int i = y * this.w + x;
			int alpha = color >>> 24;
			boolean tint = alpha > 0 && alpha < 255 && this.pixels[i] >>> 24 == 255;
			this.pixels[i] = tint ? Theme.mix(this.pixels[i], color | 0xFF000000, alpha / 255f) : color;
		}

		void fill(int x1, int y1, int x2, int y2, int color) {
			for (int y = y1; y < y2; y++) {
				for (int x = x1; x < x2; x++) this.set(x, y, color);
			}
		}

		/** A filled box with the same pixel-rounded corners as {@link Theme#box}. */
		void box(int x, int y, int w, int h, int radius, int color) {
			for (int row = 0; row < h; row++) {
				int inset = Theme.inset(Math.min(row, h - 1 - row), radius);
				this.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
			}
		}

		/** Clears the corners, leaving a rounded picture. */
		void round(int radius) {
			for (int y = 0; y < this.h; y++) {
				int inset = Theme.inset(Math.min(y, this.h - 1 - y), radius);
				this.fill(0, y, inset, y + 1, 0);
				this.fill(this.w - inset, y, this.w, y + 1, 0);
			}
		}

		/** Draws a picture made of letters, where {@code letters} and {@code colors} are the palette. */
		void picture(String[] rows, int x, int y, String letters, int... colors) {
			for (int row = 0; row < rows.length; row++) {
				for (int column = 0; column < rows[row].length(); column++) {
					int color = letters.indexOf(rows[row].charAt(column));
					if (color >= 0) this.set(x + column, y + row, colors[color]);
				}
			}
		}

		void draw(Canvas other, int x, int y) {
			for (int row = 0; row < other.h; row++) {
				for (int column = 0; column < other.w; column++) {
					int color = other.pixels[row * other.w + column];
					if (color != 0) this.set(x + column, y + row, color);
				}
			}
		}

		void copyTo(NativeImage image, int left, int top) {
			for (int y = 0; y < this.h; y++) {
				for (int x = 0; x < this.w; x++) image.setPixel(left + x, top + y, this.pixels[y * this.w + x]);
			}
		}
	}
}
