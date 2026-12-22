package dev.didiclient.client.gui;

import dev.didiclient.client.DidiClient;
import dev.didiclient.client.module.Modules;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLPixels;
import org.lwjgl.sdl.SDLSurface;
import org.lwjgl.sdl.SDL_Surface;
import org.lwjgl.system.MemoryUtil;

/** A real system cursor shaped like the buddy, so it moves with no lag. */
public final class BuddyCursor {
	private static final int BORDER = 2;

	private static long handle;
	/** Real pixels per buddy pixel in the current cursor. */
	private static int scale;
	private static int color;
	private static boolean showing;
	private static boolean failed;

	private BuddyCursor() {
	}

	/** Shows the buddy cursor. Returns false when it is switched off or the system refuses it. */
	public static boolean select() {
		showing = Modules.BUDDY_CURSOR.enabled() && !failed && show();
		return showing;
	}

	/** Another cursor has taken over, such as the one for typing. */
	public static void hidden() {
		showing = false;
	}

	/** Makes a new cursor after the window, the size setting or the theme has changed. */
	public static void update() {
		if (showing && outdated()) select();
	}

	private static boolean outdated() {
		return scale != wantedScale() || color != Theme.accent();
	}

	private static int wantedScale() {
		int fitted = Math.clamp(Math.round(Minecraft.getInstance().getWindow().getScreenHeight() / 540f), 2, 4);
		return fitted + Modules.CURSOR_SIZE.get() - 2;
	}

	private static boolean show() {
		long old = handle;

		if (handle == 0 || outdated()) {
			scale = wantedScale();
			color = Theme.accent();
			handle = create();

			if (handle == 0) {
				failed = true;
				DidiClient.LOGGER.warn("Could not create the buddy cursor: {}", SDLError.SDL_GetError());
				if (old != 0) SDLMouse.SDL_DestroyCursor(old);
				return false;
			}
		}

		boolean shown = SDLMouse.SDL_SetCursor(handle);
		if (old != 0 && old != handle) SDLMouse.SDL_DestroyCursor(old);
		return shown;
	}

	private static long create() {
		int width = Buddy.WIDTH * scale + BORDER * 2;
		int height = Buddy.HEIGHT * scale + BORDER * 2;
		ByteBuffer pixels = MemoryUtil.memAlloc(width * height * 4);

		try {
			pixels.order(ByteOrder.nativeOrder());

			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) {
					pixels.putInt((y * width + x) * 4, pixel(x - BORDER, y - BORDER));
				}
			}

			SDL_Surface surface = SDLSurface.SDL_CreateSurfaceFrom(width, height, SDLPixels.SDL_PIXELFORMAT_ARGB8888, pixels, width * 4);
			if (surface == null) return 0;

			try {
				// The click point is the top-left corner of the head, like the tip of an arrow.
				return SDLMouse.SDL_CreateColorCursor(surface, 3 * scale + 1, 1);
			} finally {
				SDLSurface.SDL_DestroySurface(surface);
			}
		} finally {
			MemoryUtil.memFree(pixels);
		}
	}

	private static int pixel(int x, int y) {
		if (solid(x, y)) {
			int column = x / scale;
			boolean eye = y / (scale * 2) == 1 && (column == Buddy.LEFT_EYE || column == Buddy.RIGHT_EYE);
			return eye ? Theme.INK : Theme.accent();
		}

		// A cream outline keeps it visible on orange buttons and dark panels alike.
		for (int dy = -BORDER; dy <= BORDER; dy++) {
			for (int dx = -BORDER; dx <= BORDER; dx++) {
				if (solid(x + dx, y + dy)) return Theme.CREAM;
			}
		}

		return 0;
	}

	private static boolean solid(int x, int y) {
		if (x < 0 || y < 0 || x >= Buddy.WIDTH * scale || y >= Buddy.HEIGHT * scale) return false;
		int row = y / (scale * 2);
		return (row < Buddy.BODY.length ? Buddy.BODY[row] : Buddy.LEGS).charAt(x / scale) == '#';
	}
}
