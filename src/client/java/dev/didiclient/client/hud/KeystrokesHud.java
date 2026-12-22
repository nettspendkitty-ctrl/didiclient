package dev.didiclient.client.hud;

import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Modules;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Movement, jump and mouse buttons that light up while held. */
public class KeystrokesHud extends HudModule {
	private static final int KEY = 18;
	private static final int GAP = 2;
	private static final int WIDTH = KEY * 3 + GAP * 2;

	public KeystrokesHud() {
		super("keystrokes", "Keystrokes", "Shows the keys you are holding", true, 0, 0.5);
	}

	@Override
	public int width() {
		return WIDTH;
	}

	@Override
	public int height() {
		return KEY * 3 + GAP * 3 + 10;
	}

	@Override
	protected void render(GuiGraphicsExtractor g, int x, int y) {
		Options options = Minecraft.getInstance().options;
		int step = KEY + GAP;
		int half = (WIDTH - GAP) / 2;
		key(g, options.keyUp, null, x + step, y, KEY, KEY);
		key(g, options.keyLeft, null, x, y + step, KEY, KEY);
		key(g, options.keyDown, null, x + step, y + step, KEY, KEY);
		key(g, options.keyRight, null, x + step * 2, y + step, KEY, KEY);
		key(g, options.keyAttack, "LMB", x, y + step * 2, half, KEY);
		key(g, options.keyUse, "RMB", x + half + GAP, y + step * 2, half, KEY);
		key(g, options.keyJump, "", x, y + step * 3, WIDTH, 10);
		g.fill(x + WIDTH / 2 - 8, y + step * 3 + 4, x + WIDTH / 2 + 8, y + step * 3 + 6,
				options.keyJump.isDown() || !Modules.HUD_PANELS.enabled() ? Theme.CREAM : Theme.text());
	}

	private static void key(GuiGraphicsExtractor g, KeyMapping key, String label, int x, int y, int w, int h) {
		boolean down = key.isDown();

		if (down) {
			Theme.box(g, x, y, w, h, Theme.ACCENT);
		} else {
			panel(g, x, y, w, h, Theme.background());
		}

		String text = label != null ? label : key.getTranslatedKeyMessage().getString();
		if (Theme.width(text) > w - 2) text = text.substring(0, 1);
		Theme.centered(g, text, x + w / 2, y + (h - 8) / 2, down || !Modules.HUD_PANELS.enabled() ? Theme.CREAM : Theme.text());
	}
}
