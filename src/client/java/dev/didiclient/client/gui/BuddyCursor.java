package dev.didiclient.client.gui;

import dev.didiclient.client.DidiClient;
import dev.didiclient.client.module.Modules;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLPixels;
import org.lwjgl.sdl.SDLSurface;
import org.lwjgl.sdl.SDL_Surface;
import org.lwjgl.system.MemoryUtil;

/** A real system cursor shaped like the buddy, so it moves with no lag. */
public final class BuddyCursor {
	private static final int SCALE = 2;
	private static final int BORDER = 2;
	private static final int WIDTH = Buddy.WIDTH * SCALE + BORDER * 2;
	private static final int HEIGHT = Buddy.HEIGHT * SCALE + BORDER * 2;
	/** The click point is the top-left corner of the head, like the tip of an arrow. */
	private static final int HOT_X = 3 * SCALE + 1;
	private static final int HOT_Y = 1;

	private static long handle;
	private static boolean failed;

	private BuddyCursor() {
	}

	/** Shows the buddy cursor. Returns false when it is switched off or the system refuses it. */
	public static boolean select() {
		if (!Modules.BUDDY_CURSOR.enabled() || failed) return false;
		if (handle == 0) handle = create();

		if (handle == 0) {
			failed = true;
			DidiClient.LOGGER.warn("Could not create the buddy cursor: {}", SDLError.SDL_GetError());
			return false;
		}

		return SDLMouse.SDL_SetCursor(handle);
	}

	private static long create() {
		ByteBuffer pixels = MemoryUtil.memAlloc(WIDTH * HEIGHT * 4);

		try {
			pixels.order(ByteOrder.nativeOrder());

			for (int y = 0; y < HEIGHT; y++) {
				for (int x = 0; x < WIDTH; x++) {
					pixels.putInt((y * WIDTH + x) * 4, pixel(x - BORDER, y - BORDER));
				}
			}

			SDL_Surface surface = SDLSurface.SDL_CreateSurfaceFrom(WIDTH, HEIGHT, SDLPixels.SDL_PIXELFORMAT_ARGB8888, pixels, WIDTH * 4);
			if (surface == null) return 0;

			try {
				return SDLMouse.SDL_CreateColorCursor(surface, HOT_X, HOT_Y);
			} finally {
				SDLSurface.SDL_DestroySurface(surface);
			}
		} finally {
			MemoryUtil.memFree(pixels);
		}
	}

	private static int pixel(int x, int y) {
		if (solid(x, y)) {
			int column = x / SCALE;
			boolean eye = y / (SCALE * 2) == 1 && (column == Buddy.LEFT_EYE || column == Buddy.RIGHT_EYE);
			return eye ? Theme.INK : Theme.ACCENT;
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
		if (x < 0 || y < 0 || x >= Buddy.WIDTH * SCALE || y >= Buddy.HEIGHT * SCALE) return false;
		int row = y / (SCALE * 2);
		return (row < Buddy.BODY.length ? Buddy.BODY[row] : Buddy.LEGS).charAt(x / SCALE) == '#';
	}
}
