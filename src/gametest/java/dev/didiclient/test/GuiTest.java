package dev.didiclient.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.Config;
import dev.didiclient.client.gui.BuddyBurst;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.HudEditScreen;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.hud.HudModule;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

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
		this.click(context, 60, 100);
		check(context.computeOnClient(_ -> BuddyBurst.count()) == Modules.CLICK_AMOUNT.get(), "a click should shoot buddies");
		this.pause(context, 150);
		context.takeScreenshot("title_burst");

		context.setScreen(() -> new MenuScreen(new DidiTitleScreen()));
		this.pause(context, 900);
		context.takeScreenshot("menu_from_title");
		context.setScreen(DidiTitleScreen::new);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			context.takeScreenshot("hud");

			context.getInput().pressKey(InputConstants.KEY_RSHIFT);
			context.waitForScreen(MenuScreen.class);
			this.pause(context, 160);
			context.takeScreenshot("menu_opening");
			this.pause(context, 900);
			context.takeScreenshot("menu");

			this.testMenuInput(context);

			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			this.pause(context, 1000);
			context.takeScreenshot("menu_cream");
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());

			context.setScreen(() -> new HudEditScreen(null));
			context.waitTick();
			this.testHudDrag(context);
			context.takeScreenshot("hud_editor");
			context.setScreen(() -> null);
		}
	}

	/** Positions are in GUI pixels, for the default 427x240 test window (GUI scale 2). */
	private void testMenuInput(ClientGameTestContext context) {
		Module fps = module("fps");
		boolean before = fps.enabled();
		this.click(context, 380, 78);
		check(fps.enabled() != before, "clicking a card should toggle it");
		this.click(context, 380, 78);
		check(fps.enabled() == before, "clicking again should toggle it back");

		this.click(context, 75, 94); // Theme category
		this.pause(context, 600);
		this.click(context, 356, 110); // "+" on Click buddies
		this.pause(context, 600);
		context.takeScreenshot("menu_theme");

		// The slider track runs from x = 306 to 386.
		this.drag(context, 380, 132, 346, 132);
		int amount = Modules.CLICK_AMOUNT.get();
		check(amount >= 10 && amount <= 11, "slider should be in the middle, was " + amount);
		Modules.CLICK_AMOUNT.set(8);
	}

	/** Animations run on real time, not on ticks. */
	private void pause(ClientGameTestContext context, int millis) {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) context.waitTick();
	}

	private void testHudDrag(ClientGameTestContext context) {
		HudModule fps = (HudModule) module("fps");
		this.drag(context, 10, 10, 210, 60);
		int[] moved = context.computeOnClient(_ -> new int[] {fps.x(427), fps.y(240)});
		check(Math.abs(moved[0] - 204) <= 2 && Math.abs(moved[1] - 54) <= 2,
				"dragged to " + moved[0] + ", " + moved[1]);

		context.runOnClient(_ -> {
			Config.save();
			fps.moveTo(0, 0, 427, 240);
			Config.load();
			check(Math.abs(fps.x(427) - moved[0]) <= 1, "position should survive a save and load");
		});
	}

	private void click(ClientGameTestContext context, int x, int y) {
		context.getInput().setCursorPos(x * 2, y * 2);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	private void drag(ClientGameTestContext context, int x1, int y1, int x2, int y2) {
		context.getInput().setCursorPos(x1 * 2, y1 * 2);
		context.waitTick();
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.getInput().setCursorPos(x2 * 2, y2 * 2);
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
