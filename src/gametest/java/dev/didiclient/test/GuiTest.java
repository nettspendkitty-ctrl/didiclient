package dev.didiclient.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.Config;
import dev.didiclient.client.gui.BuddyBurst;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.HudEditScreen;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.gui.Scale;
import dev.didiclient.client.hud.HudModule;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/** Opens every screen in the real game and takes screenshots of them. */
public class GuiTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitForScreen(DidiTitleScreen.class);
		context.setScreen(DidiTitleScreen::new); // Replay the entrance now that loading is over.
		this.pause(context, 550);
		context.takeScreenshot("title_entering");
		this.pause(context, 1500);
		context.takeScreenshot("title");
		this.clickPixel(context, 120, 200);
		check(context.computeOnClient(_ -> BuddyBurst.count()) == Modules.CLICK_AMOUNT.get(), "a click should shoot buddies");
		this.pause(context, 150);
		context.takeScreenshot("title_burst");

		for (int size : new int[] {1, 2, 4, 8}) {
			this.pause(context, 1300);
			context.runOnClient(_ -> Modules.CLICK_SIZE.set(size));
			this.clickPixel(context, 427, 420);
			this.pause(context, 200);
			context.takeScreenshot("burst_size_" + size);
		}

		context.runOnClient(_ -> Modules.CLICK_SIZE.set(2));

		for (int[] size : new int[][] {{640, 480}, {854, 480}, {1280, 720}, {1200, 500}, {320, 240}}) {
			for (int guiScale : new int[] {0, 1, 2}) {
				// GUI Scale 0 is "auto"; use that round to try our biggest size.
				if (guiScale == 0) this.sizes(context, 4);
				this.testSize(context, size[0], size[1], guiScale);
				this.sizes(context, 0);
			}
		}

		context.runOnClient(client -> client.options.guiScale().set(0));
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(2);
		context.setScreen(() -> new MenuScreen(new DidiTitleScreen()));
		this.pause(context, 900);
		context.takeScreenshot("menu_from_title");
		context.setScreen(DidiTitleScreen::new);

		this.testVanillaScreens(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("hud");

			context.getInput().pressKey(InputConstants.KEY_RSHIFT);
			context.waitForScreen(MenuScreen.class);
			context.setScreen(() -> null);

			context.getInput().pressKey(options -> options.keyChat);
			context.waitTick();
			context.getInput().typeChars("/didi");
			context.getInput().holdKeyFor(InputConstants.KEY_RETURN, 0);
			context.waitForScreen(MenuScreen.class);
			this.pause(context, 160);
			context.takeScreenshot("menu_opening");
			this.pause(context, 900);
			context.takeScreenshot("menu");
			int[] move = this.pixel(context, 73, 208);
			context.getInput().setCursorPos(move[0], move[1]);
			this.pause(context, 400);
			context.takeScreenshot("menu_move_button");

			this.testMenuInput(context);

			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			this.pause(context, 1000);
			context.takeScreenshot("menu_cream");
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());

			context.setScreen(() -> new PauseScreen(true));
			context.waitTicks(3);
			context.takeScreenshot("vanilla_pause");
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.waitTicks(3);
			context.takeScreenshot("vanilla_inventory");

			context.setScreen(() -> new HudEditScreen(null));
			context.waitTick();
			this.testHudDrag(context);
			context.takeScreenshot("hud_editor");
			context.setScreen(() -> null);
		}

		// The world made above is now in the list; select it.
		this.show(context, "world_list", () -> new SelectWorldScreen(new DidiTitleScreen()));
		this.pause(context, 700);
		this.clickPixel(context, 480, 130);
		this.pause(context, 1300);
		context.takeScreenshot("vanilla_world_selected");
		context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
		this.show(context, "options_cream", () -> new OptionsScreen(new DidiTitleScreen(), Minecraft.getInstance().options));
		context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
		context.setScreen(DidiTitleScreen::new);
	}

	/** Clicks through the title screen and the menu in one window size, at one GUI Scale option. */
	private void testSize(ClientGameTestContext context, int width, int height, int guiScale) {
		String name = width + "x" + height + "_gui" + guiScale;
		context.getInput().resizeWindow(width, height);
		context.runOnClient(client -> client.options.guiScale().set(guiScale));
		context.waitTicks(2);
		context.setScreen(DidiTitleScreen::new);
		this.pause(context, 1300);
		context.takeScreenshot("title_" + name);

		// The "Didi Client" button, found through its real position.
		float titleScale = context.computeOnClient(client -> Scale.fit(300, 214, Modules.MAIN_SIZE.get()) * client.getWindow().getGuiScale());
		int layoutHeight = (int) (height / titleScale);
		int buttonY = Math.max(10, layoutHeight / 2 - 98) + 78 + 48 + 10;
		check((buttonY + 34) * titleScale <= height, "title buttons should fit in " + name);
		this.clickPixel(context, width / 2, Math.round(buttonY * titleScale));
		check(context.computeOnClient(client -> client.gui.screen() instanceof MenuScreen), "title button missed in " + name);

		this.pause(context, 500);
		this.click(context, 50, 92); // Buddy category
		this.pause(context, 500);
		Module burst = module("click_buddies");
		boolean before = burst.enabled();
		this.click(context, -33, 91);
		check(burst.enabled() != before, "menu click missed in " + name);
		this.click(context, -33, 91);
		context.getInput().setCursorPos(0, 0);
		context.takeScreenshot("menu_" + name);
	}

	private void sizes(ClientGameTestContext context, int size) {
		context.runOnClient(_ -> {
			Modules.MAIN_SIZE.set(size);
			Modules.MENU_SIZE.set(size);
		});
	}

	private void testVanillaScreens(ClientGameTestContext context) {
		this.show(context, "options", () -> new OptionsScreen(new DidiTitleScreen(), Minecraft.getInstance().options));
		context.clickScreenButton("options.video");
		context.waitTicks(3);
		context.takeScreenshot("vanilla_video");
		this.show(context, "controls", () -> new KeyBindsScreen(new DidiTitleScreen(), Minecraft.getInstance().options));
		this.show(context, "multiplayer", () -> new JoinMultiplayerScreen(new DidiTitleScreen()));
		context.clickScreenButton("selectServer.add");
		context.waitTicks(3);
		context.takeScreenshot("vanilla_add_server");
		this.show(context, "multiplayer_warning", () -> new SafetyScreen(new DidiTitleScreen()));
		this.show(context, "worlds", () -> new SelectWorldScreen(new DidiTitleScreen()));
		context.setScreen(DidiTitleScreen::new);
	}

	private void show(ClientGameTestContext context, String name, Supplier<Screen> screen) {
		context.setScreen(screen::get);
		this.pause(context, 300);
		context.takeScreenshot("vanilla_" + name);
	}

	private void testMenuInput(ClientGameTestContext context) {
		this.click(context, 50, 158); // Theme category
		this.pause(context, 600);
		this.click(context, 200, 133); // Sizes
		this.pause(context, 1000);
		context.takeScreenshot("menu_theme");

		// The slider track runs from 105 to 25 before the right edge, in the row under the third card.
		this.drag(context, -105, 176, -65, 176);
		check(Modules.MENU_SIZE.get() == 1, "slider should be in the middle, was " + Modules.MENU_SIZE.get());
		Modules.MENU_SIZE.set(0);

		this.click(context, 50, 92); // Buddy category
		this.pause(context, 600);
		this.click(context, -55, 91); // "+" on Click buddies
		this.pause(context, 600);
		this.drag(context, -68, 134, -25, 134);
		check(Modules.CLICK_SIZE.get() == 8, "buddy size slider should reach the end, was " + Modules.CLICK_SIZE.get());
		this.pause(context, 200);
		context.takeScreenshot("burst_setting");
		Modules.CLICK_SIZE.set(2);
		this.click(context, -55, 91);
		this.pause(context, 600);
		this.click(context, -55, 133); // "+" on Buddy cursor
		this.pause(context, 600);

		for (int x : new int[] {-105, -82, -25}) {
			this.drag(context, -68, 158, x, 158);
			this.pause(context, 1200);
			context.takeScreenshot("cursor_size_" + Modules.CURSOR_SIZE.get());
		}

		check(Modules.CURSOR_SIZE.get() == 8, "cursor slider should reach the end, was " + Modules.CURSOR_SIZE.get());
		Modules.CURSOR_SIZE.set(2);
	}

	/** Animations run on real time, not on ticks. */
	private void pause(ClientGameTestContext context, int millis) {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) context.waitTick();
	}

	private void testHudDrag(ClientGameTestContext context) {
		HudModule buddy = (HudModule) module("buddy");
		int[] start = context.computeOnClient(_ -> new int[] {buddy.x(427), buddy.y(240)});
		this.dragPixels(context, start[0] * 2 + 20, start[1] * 2 + 20, 420, 120);
		int[] moved = context.computeOnClient(_ -> new int[] {buddy.x(427), buddy.y(240)});
		check(Math.abs(moved[0] - 200) <= 2 && Math.abs(moved[1] - 50) <= 2,
				"dragged to " + moved[0] + ", " + moved[1]);

		context.runOnClient(_ -> {
			Config.save();
			buddy.moveTo(0, 0, 427, 240);
			Config.load();
			check(Math.abs(buddy.x(427) - moved[0]) <= 1, "position should survive a save and load");
		});
	}

	/** From menu layout units to window pixels; the menu is always centred. */
	private int[] pixel(ClientGameTestContext context, int x, int y) {
		return context.computeOnClient(client -> {
			var window = client.getWindow();
			float scale = Scale.fit(390, 236, Modules.MENU_SIZE.get()) * window.getGuiScale();
			int width = MenuScreen.widthIn(window.getWidth() / scale);
			int height = MenuScreen.heightIn(window.getHeight() / scale);
			// Negative numbers count from the right.
			float left = x < 0 ? x + width / 2f : x - width / 2f;
			return new int[] {Math.round(window.getWidth() / 2f + left * scale), Math.round(window.getHeight() / 2f + (y - height / 2f) * scale)};
		});
	}

	private void click(ClientGameTestContext context, int x, int y) {
		int[] pixel = this.pixel(context, x, y);
		this.clickPixel(context, pixel[0], pixel[1]);
	}

	private void clickPixel(ClientGameTestContext context, int x, int y) {
		context.getInput().setCursorPos(x, y);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private void drag(ClientGameTestContext context, int x1, int y1, int x2, int y2) {
		int[] from = this.pixel(context, x1, y1);
		int[] to = this.pixel(context, x2, y2);
		this.dragPixels(context, from[0], from[1], to[0], to[1]);
	}

	private void dragPixels(ClientGameTestContext context, int x1, int y1, int x2, int y2) {
		context.getInput().setCursorPos(x1, y1);
		context.waitTick();
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().setCursorPos(x2, y2);
		context.waitTicks(2);
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private static Module module(String id) {
		return Modules.ALL.stream().filter(module -> module.id.equals(id)).findFirst().orElseThrow();
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
