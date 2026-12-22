package dev.didiclient.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.gui.InventorySkin;
import dev.didiclient.client.module.Modules;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.inventory.MenuType;

/** Opens every kind of container and tries the hotbar. */
public class InventoryTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(854, 480);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();

			context.runOnClient(client -> client.options.chatVisibility().set(ChatVisiblity.HIDDEN));

			for (String command : List.of("difficulty normal", "gamerule natural_health_regeneration false", "give @a diamond_sword", "give @a grass_block 64", "give @a coal 12", "give @a oak_planks 33",
					"give @a crafting_table 5", "give @a iron_ingot 20", "item replace entity @a weapon.offhand with torch 16",
					"item replace entity @a armor.head with iron_helmet", "effect give @a speed 600", "xp set @a 7 levels", "xp set @a 11 points", "recipe give @a *")) {
				world.getServer().runCommand(command);
			}

			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setHealth(9));
			context.waitTicks(30);
			check(context.computeOnClient(client -> client.player.getHealth()) < 20, "the player should be hurt");
			context.runOnClient(client -> client.gui.toastManager().clear());
			context.waitTicks(2);
			context.takeScreenshot("inv_hotbar");
			context.getInput().pressKey(options -> options.keyHotbarSlots[4]);
			context.waitTicks(20);
			check(context.computeOnClient(client -> client.player.getInventory().getSelectedSlot()) == 4, "slot 5 should be picked");
			context.takeScreenshot("inv_hotbar_slot5");

			for (String state : List.of("poison", "wither", "absorption")) {
				world.getServer().runCommand("effect clear @a");
				world.getServer().runCommand("effect give @a " + state + " 30");
				context.waitTicks(12);
				context.takeScreenshot("inv_hearts_" + state);
			}

			world.getServer().runCommand("effect clear @a");
			context.runOnClient(_ -> Modules.BUDDY_HEARTS.value = false);
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			world.getServer().runCommand("xp set @a 8 levels");
			context.waitTicks(3);
			context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
			context.waitTicks(2);
			context.takeScreenshot("inv_hearts_plain_cream");
			context.runOnClient(_ -> Modules.BUDDY_HEARTS.value = true);
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			context.waitTicks(20);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(InventoryScreen.class);
			context.getInput().setCursorPos(427, 350);
			context.waitTicks(5);
			check(context.computeOnClient(client -> InventorySkin.skinned(client.gui.screen())), "the inventory should be themed");
			context.takeScreenshot("inv_survival");

			for (int i = 0; i < 12; i++) {
				long end = System.currentTimeMillis() + 1300;
				while (System.currentTimeMillis() < end) context.waitTick();
				context.takeScreenshot("inv_walk_" + (char) ('a' + i));
			}

			context.getInput().setCursorPos(427 - 176 + 208 + 20, 240 - 166 + 122 + 18); // Recipe book
			context.waitTick();
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(10);
			context.takeScreenshot("inv_recipe_book");
			// Long enough for the buddy to reach the side the book is on.
			long beside = System.currentTimeMillis() + 11500;
			while (System.currentTimeMillis() < beside) context.waitTick();
			context.takeScreenshot("inv_walk_book");
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			context.waitTicks(25);
			context.takeScreenshot("inv_recipe_book_cream");
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(25);
			context.runOnClient(_ -> Modules.INVENTORY.toggle());
			context.waitTicks(2);
			check(!context.computeOnClient(client -> InventorySkin.skinned(client.gui.screen())), "the theme should switch off");
			context.takeScreenshot("inv_off");
			context.runOnClient(_ -> Modules.INVENTORY.toggle());

			Map<String, MenuType<?>> menus = new LinkedHashMap<>();
			menus.put("chest", MenuType.GENERIC_9x3);
			menus.put("double_chest", MenuType.GENERIC_9x6);
			menus.put("crafting", MenuType.CRAFTING);
			menus.put("furnace", MenuType.FURNACE);
			menus.put("enchanting", MenuType.ENCHANTMENT);
			menus.put("anvil", MenuType.ANVIL);
			menus.put("beacon", MenuType.BEACON);
			menus.put("brewing", MenuType.BREWING_STAND);
			menus.put("villager", MenuType.MERCHANT);
			menus.put("loom", MenuType.LOOM);
			menus.put("stonecutter", MenuType.STONECUTTER);
			menus.put("smithing", MenuType.SMITHING);
			menus.put("grindstone", MenuType.GRINDSTONE);
			menus.put("cartography", MenuType.CARTOGRAPHY_TABLE);
			menus.put("hopper", MenuType.HOPPER);
			menus.put("dispenser", MenuType.GENERIC_3x3);
			menus.put("shulker", MenuType.SHULKER_BOX);
			menus.put("crafter", MenuType.CRAFTER_3x3);

			context.runOnClient(client -> MenuScreens.create(MenuType.GENERIC_9x6, client, 99, Component.literal("small")));
			long until = System.currentTimeMillis() + 3000;
			while (System.currentTimeMillis() < until) context.waitTick();
			context.takeScreenshot("inv_walk_small");

			menus.forEach((name, type) -> {
				context.runOnClient(client -> MenuScreens.create(type, client, 99, Component.literal(name)));
				if (type == MenuType.FURNACE) {
					// Half burnt and half cooked.
					context.runOnClient(client -> {
						int[] progress = {100, 200, 100, 200};
						for (int i = 0; i < 4; i++) client.player.containerMenu.setData(i, progress[i]);
					});
				}

				context.waitTicks(6);
				check(context.computeOnClient(client -> InventorySkin.skinned(client.gui.screen())), name + " should be themed");
				context.takeScreenshot("inv_box_" + name);
			});

			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			context.runOnClient(client -> MenuScreens.create(MenuType.CRAFTING, client, 99, Component.literal("Cream")));
			long faded = System.currentTimeMillis() + 1500;
			while (System.currentTimeMillis() < faded) context.waitTick();
			context.takeScreenshot("inv_box_cream");
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			faded = System.currentTimeMillis() + 1500;
			while (System.currentTimeMillis() < faded) context.waitTick();

			context.runOnClient(client -> client.gui.setScreen(null));
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			context.setScreen(() -> new CreativeModeInventoryScreen(Minecraft.getInstance().player,
					Minecraft.getInstance().player.connection.enabledFeatures(), false));
			context.waitTicks(5);
			context.takeScreenshot("inv_creative");
			context.setScreen(() -> null);
			context.runOnClient(_ -> Modules.HOTBAR.toggle());
			context.waitTicks(3);
			context.takeScreenshot("inv_hotbar_off");
			context.runOnClient(_ -> Modules.HOTBAR.toggle());
		}
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
