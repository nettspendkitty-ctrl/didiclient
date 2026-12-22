package dev.didiclient.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.module.Modules;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.inventory.MenuType;

/** Shows all kinds of screens in cream mode, to check that everything is light and every text can be read. */
public class CreamTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(854, 480);
		context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
		Map<String, Function<Minecraft, Screen>> menus = new LinkedHashMap<>();
		menus.put("title", _ -> new DidiTitleScreen());
		menus.put("options", client -> new OptionsScreen(new DidiTitleScreen(), client.options));
		menus.put("controls", client -> new KeyBindsScreen(new DidiTitleScreen(), client.options));
		menus.put("language", client -> new LanguageSelectScreen(new DidiTitleScreen(), client.options, client.getLanguageManager()));
		menus.put("packs", client -> new PackSelectionScreen(client.getResourcePackRepository(), _ -> { },
				client.getResourcePackDirectory(), Component.translatable("resourcePack.title")));
		menus.put("warning", _ -> new SafetyScreen(new DidiTitleScreen()));
		menus.put("confirm", _ -> new ConfirmScreen(_ -> { }, Component.literal("Delete this world?"),
				Component.literal("'New World' will be lost forever!")));
		menus.put("multiplayer", _ -> new JoinMultiplayerScreen(new DidiTitleScreen()));
		menus.forEach((name, menu) -> show(context, name, menu));
		context.clickScreenButton("selectServer.add");
		context.getInput().typeChars("My server");
		pause(context, 200);
		context.takeScreenshot("cream_add_server");
		show(context, "options", menus.get("options"));
		context.clickScreenButton("options.video");
		pause(context, 200);
		context.takeScreenshot("cream_video");
		context.runOnClient(client -> CreateWorldScreen.openFresh(client, () -> { }));
		context.waitForScreen(CreateWorldScreen.class);
		pause(context, 300);
		context.takeScreenshot("cream_create_world");

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();

			for (String command : List.of("gamerule natural_health_regeneration false", "give @a grass_block 64", "give @a diamond_sword[enchantments={sharpness:5}]",
					"give @a golden_apple 3", "effect give @a speed 600", "effect give @a strength 600", "xp set @a 27 levels", "xp set @a 40 points",
					"item replace entity @a armor.head with iron_helmet", "recipe give @a *")) {
				world.getServer().runCommand(command);
			}

			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setHealth(9));
			context.waitTicks(30);
			context.runOnClient(client -> client.options.chatVisibility().set(ChatVisiblity.HIDDEN));
			context.runOnClient(client -> client.gui.toastManager().clear());
			pause(context, 700);
			context.takeScreenshot("cream_hud");
			show(context, "pause", _ -> new PauseScreen(true));
			show(context, "stats", client -> new StatsScreen(null, client.player.getStats()));
			show(context, "advancements", client -> new AdvancementsScreen(client.player.connection.getAdvancements()));
			show(context, "chat", _ -> new ChatScreen("Hello", false));
			show(context, "death", client -> new DeathScreen(Component.literal("You fell"), false, client.player));

			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.getInput().setCursorPos(427 - 176 + 16 + 36 + 16, 240 - 166 + 284 + 16); // The sword, for its tooltip
			pause(context, 400);
			context.takeScreenshot("cream_inventory");
			context.getInput().setCursorPos(427 - 176 + 208 + 20, 240 - 166 + 122 + 18); // Recipe book
			context.waitTick();
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			pause(context, 1000);
			context.takeScreenshot("cream_recipe_book");
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.getInput().setCursorPos(5, 5);

			for (var type : Map.of("enchanting", MenuType.ENCHANTMENT, "anvil", MenuType.ANVIL, "beacon", MenuType.BEACON,
					"loom", MenuType.LOOM, "brewing", MenuType.BREWING_STAND, "stonecutter", MenuType.STONECUTTER, "chest", MenuType.GENERIC_9x6).entrySet()) {
				context.runOnClient(client -> MenuScreens.create(type.getValue(), client, 99, Component.literal(type.getKey())));
				pause(context, 200);
				context.takeScreenshot("cream_" + type.getKey());
			}

			context.runOnClient(client -> client.gui.setScreen(null));
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			show(context, "creative", client -> new CreativeModeInventoryScreen(client.player, client.player.connection.enabledFeatures(), false));
			context.setScreen(() -> null);
		}

		show(context, "worlds", _ -> new SelectWorldScreen(new DidiTitleScreen()));
		pause(context, 500);
		context.getInput().setCursorPos(480, 130);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		pause(context, 1300);
		context.takeScreenshot("cream_worlds");
		context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
		context.setScreen(DidiTitleScreen::new);
	}

	private static void show(ClientGameTestContext context, String name, Function<Minecraft, Screen> screen) {
		context.setScreen(() -> screen.apply(Minecraft.getInstance()));
		pause(context, name.equals("title") ? 1600 : 300);
		context.takeScreenshot("cream_" + name);
	}

	/** Animations run on real time, not on ticks. */
	private static void pause(ClientGameTestContext context, int millis) {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) context.waitTick();
	}
}
