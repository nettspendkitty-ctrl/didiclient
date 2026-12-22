package dev.didiclient.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.Config;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.DropdownScreen;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.gui.Scale;
import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Modules;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;

/** Colour themes, sizes from 1 to 4 and the dropdown menu. */
public class ThemeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitForScreen(DidiTitleScreen.class);
		this.sizes(context);
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(2);
		this.dropdown(context);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("give @a minecraft:diamond_sword");
			world.getServer().runCommand("give @a minecraft:grass_block 64");
			world.getServer().runCommand("xp add @a 27 levels");
			world.getServer().runCommand("xp add @a 60 points");
			context.waitTicks(30);

			for (var theme : Modules.THEME.options) {
				context.runOnClient(_ -> Modules.THEME.set(theme));
				String name = theme.name().toLowerCase();
				this.worldShots(context, name);
			}

			context.runOnClient(_ -> {
				Modules.CREAM_MODE.toggle();
				Modules.THEME.set(Modules.THEME.options.get(4));
			});
			this.pause(context, 700);
			this.worldShots(context, "ocean_cream");
			context.runOnClient(_ -> Modules.DROPDOWN.toggle());
			context.setScreen(() -> MenuScreen.open(null));
			this.pause(context, 900);
			context.takeScreenshot("theme_dropdown_cream_world");
			context.runOnClient(_ -> {
				Modules.DROPDOWN.toggle();
				Modules.THEME.set(Modules.THEME.options.getLast());
			});
			context.waitTicks(3);
			this.click(context, 213 - 190 + 50, 120 - 113 + 122); // Theme
			this.pause(context, 600);
			this.click(context, 213 + 10, 120 - 113 + 38); // Color theme
			this.pause(context, 700);
			context.takeScreenshot("theme_normal_colors");
			context.runOnClient(_ -> {
				Modules.CREAM_MODE.toggle();
				Modules.THEME.set(Modules.THEME.options.getFirst());
			});
			context.setScreen(() -> null);
		}
	}

	private void worldShots(ClientGameTestContext context, String name) {
		context.setScreen(() -> null);
		this.pause(context, 600);
		context.takeScreenshot("theme_hud_" + name);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		this.pause(context, 500);
		context.takeScreenshot("theme_inventory_" + name);
	}

	private void sizes(ClientGameTestContext context) {
		context.getInput().resizeWindow(1920, 1080);
		context.waitTicks(2);
		float before = 0;

		for (int size = 1; size <= 4; size++) {
			int wanted = size;
			context.runOnClient(_ -> {
				Modules.MAIN_SIZE.set(wanted);
				Modules.MENU_SIZE.set(wanted);
			});
			context.setScreen(DidiTitleScreen::new);
			this.pause(context, 1300);
			context.takeScreenshot("theme_size_title_" + size);
			context.setScreen(() -> MenuScreen.open(new DidiTitleScreen()));
			this.pause(context, 600);
			context.takeScreenshot("theme_size_menu_" + size);
			float pixels = context.computeOnClient(client -> Scale.fit(300, 214, wanted) * client.getWindow().getGuiScale());
			check(Math.abs(pixels - size) < 0.01f && pixels > before, "size " + size + " should be " + size + " pixels, was " + pixels);
			before = pixels;
		}

		check(context.computeOnClient(_ -> DidiTitleScreen.sizeLimit()) == 4, "all four sizes should fit in full HD");
		context.runOnClient(_ -> {
			Modules.MAIN_SIZE.set(0);
			Modules.MENU_SIZE.set(0);
		});
	}

	private void dropdown(ClientGameTestContext context) {
		context.setScreen(() -> MenuScreen.open(new DidiTitleScreen()));
		this.pause(context, 700);
		context.takeScreenshot("theme_normal");

		for (int i = 0; i < 3; i++) {
			this.pause(context, 500);
			context.takeScreenshot("text_wave_" + i);
		}

		context.runOnClient(_ -> Modules.ANIMATED_TEXT.toggle());
		context.waitTicks(2);
		context.takeScreenshot("text_still");
		context.runOnClient(_ -> Modules.ANIMATED_TEXT.toggle());
		// At 854x480 the menus are drawn at two pixels per unit, so the layout is 427x240.
		this.click(context, 213 - 190 + 46, 120 - 113 + 210);
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.gui.screen() instanceof DropdownScreen), "the button should open the dropdown menu");
		this.pause(context, 900);
		context.takeScreenshot("theme_dropdown");

		// Panels start at x = 25, 153 and 281, with rows of 17 from y = 36. Buddy is under the dashboard, from y = 141.
		boolean burst = Modules.CLICK_BUDDIES.enabled();
		this.click(context, 60, 141 + 17 + 8);
		check(Modules.CLICK_BUDDIES.enabled() != burst, "a click should switch a module");
		this.click(context, 60, 141 + 17 + 8);

		this.click(context, 261, 44); // The arrow on Inventory
		context.getInput().setCursorPos(0, 0);
		this.pause(context, 1500);
		context.takeScreenshot("dropdown_toggle");
		boolean border = Modules.INVENTORY_BUDDY.value;
		this.click(context, 250, 36 + 16 + 10);
		check(Modules.INVENTORY_BUDDY.value != border, "a click should switch a setting");
		this.click(context, 250, 36 + 16 + 10);
		this.click(context, 261, 44);
		this.pause(context, 500);

		this.click(context, 320, 44); // Color theme opens its settings
		this.pause(context, 600);

		for (int i = 0; i < 8; i++) {
			int wanted = i;
			this.click(context, 281 + 3 + 7 + i * 11 + 5, 36 + 16 + 20);
			check(context.computeOnClient(_ -> Modules.THEME.get() == Modules.THEME.options.get(wanted)), "swatch " + i + " missed");
			this.pause(context, 500);
			context.takeScreenshot("theme_dropdown_" + Modules.THEME.get().name().toLowerCase());
		}

		// The colour slider of the custom theme, 100 units long.
		int before = context.computeOnClient(_ -> Theme.accent());
		int sliderY = 36 + 16 + 28 + 18;
		this.drag(context, 300, sliderY, 370, sliderY);
		context.waitTicks(2);
		check(context.computeOnClient(_ -> Theme.accent()) != before, "the slider should change the colour");
		context.takeScreenshot("theme_dropdown_custom_moved");
		int custom = context.computeOnClient(_ -> Theme.accent());

		context.runOnClient(_ -> {
			Config.save();
			Modules.THEME.set(Modules.THEME.options.getFirst());
			Config.load();
			check(Modules.palette().accent() == custom, "a custom colour should survive a save and load");
		});

		context.setScreen(DidiTitleScreen::new);
		this.pause(context, 1500);
		context.takeScreenshot("theme_title_custom");
		context.setScreen(() -> new OptionsScreen(new DidiTitleScreen(), Minecraft.getInstance().options));
		this.pause(context, 300);
		context.takeScreenshot("theme_options_custom");
		context.runOnClient(_ -> Modules.THEME.set(Modules.THEME.options.getFirst()));

		context.setScreen(() -> MenuScreen.open(new DidiTitleScreen()));
		this.pause(context, 900);
		check(context.computeOnClient(client -> client.gui.screen() instanceof DropdownScreen), "the dropdown menu should be remembered");
		this.click(context, 180, 25); // Folds "In game"
		this.pause(context, 500);
		this.drag(context, 180, 25, 190, 65);
		this.pause(context, 300);
		context.takeScreenshot("theme_dropdown_moved");
		this.drag(context, 190, 65, 180, 25);
		this.click(context, 180, 25);

		for (int[] size : new int[][] {{320, 240}, {640, 480}, {1280, 720}, {1200, 500}}) {
			context.getInput().resizeWindow(size[0], size[1]);
			this.pause(context, 500);
			context.takeScreenshot("theme_dropdown_" + size[0] + "x" + size[1]);
		}

		context.getInput().resizeWindow(854, 480);
		context.waitTicks(3);
		this.click(context, 60, 226);
		context.waitTicks(3);
		check(context.computeOnClient(client -> client.gui.screen() instanceof MenuScreen), "the button should bring the normal menu back");
		context.setScreen(DidiTitleScreen::new);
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

	private void pause(ClientGameTestContext context, int millis) {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) context.waitTick();
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
