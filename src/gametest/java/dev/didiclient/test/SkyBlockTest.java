package dev.didiclient.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.gui.CardMenu;
import dev.didiclient.client.gui.HudEditScreen;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.skyblock.Chests;
import dev.didiclient.client.skyblock.Mining;
import dev.didiclient.client.skyblock.Pet;
import dev.didiclient.client.skyblock.Pickaxe;
import dev.didiclient.client.skyblock.Powder;
import dev.didiclient.client.skyblock.SkyBlock;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/** Copies the texts and menus of SkyBlock, and looks at the hand and the cat parts. */
public class SkyBlockTest implements FabricClientGameTest {
	private static final List<Integer> CLICKS = new ArrayList<>();

	@Override
	public void runTest(ClientGameTestContext context) {
		context.getInput().resizeWindow(854, 480);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();

			for (String command : List.of("gamerule send_command_feedback false", "time set noon", "gamemode creative @a",
					"scoreboard objectives add side dummy \"SKYBLOCK\"", "scoreboard objectives setdisplay sidebar side", "scoreboard players set x side 1")) {
				this.run(world, command);
			}

			context.waitTicks(25);
			check(SkyBlock.present(), "this should look like SkyBlock");
			this.testTexts(context, world);
			this.testMining(context, world);
			this.testMenus(context, world);
			this.testLooks(context, world);
		}
	}

	private void testTexts(ClientGameTestContext context, TestSingleplayerContext world) {
		this.say(world, "You used your Mining Speed Boost Pickaxe Ability!");
		this.say(world, "Autopet equipped your [Lvl 87] Bal! VIEW RULE");
		this.say(world, "CHEST LOCKPICKED");
		this.say(world, "    \u1805 Mithril Powder x1,234");
		this.say(world, "    \u2748 Gemstone Powder x2,000");
		this.say(world, "<Someone> Mithril Powder x999,999");
		this.say(world, "2X POWDER STARTED!");
		context.waitTicks(5);
		check(Pickaxe.active() && Pickaxe.state().startsWith("Active"), "the ability should be active, was " + Pickaxe.state());
		check(Powder.MITHRIL.total() == 1234 && Powder.GEMSTONE.total() == 2000, "powder should be counted once, without what players say");
		check(Powder.chests() == 1 && Powder.doubled() > 0, "chests and double powder should be noticed");
		check(Pet.name().equals("Bal") && Pet.level() == 87, "the pet should be known, was " + Pet.name());
		context.waitTicks(5);
		context.takeScreenshot("sky_hud");

		context.runOnClient(_ -> SkyBlock.skip(21_000));
		check(!Pickaxe.active(), "the ability should have run out");
		this.tab(context, " Mining Speed Boost: 1m 23s");
		check(!Pickaxe.ready() && Pickaxe.state().startsWith("1m 2"), "the player list should tell the cooldown, was " + Pickaxe.state());
		this.tab(context, " [Lvl 88] Bal");
		check(Pet.level() == 88, "the player list should tell the level, was " + Pet.level());
		this.say(world, "Mining Speed Boost is now available!");
		context.waitTicks(3);
		check(Pickaxe.ready(), "the ability should be ready");
		context.setScreen(() -> new HudEditScreen(null));
		context.waitTicks(4);
		context.takeScreenshot("sky_hud_editor");
		context.setScreen(() -> null);
	}

	private void tab(ClientGameTestContext context, String line) {
		context.runOnClient(client -> client.getConnection().getPlayerInfo(client.player.getUUID()).setTabListDisplayName(Component.literal(line)));
		context.waitTicks(14);
	}

	private void testMining(ClientGameTestContext context, TestSingleplayerContext world) {
		this.run(world, "execute as @a at @s run tp @s ~ ~ ~ 0 20");
		this.run(world, "execute at @a run fill ~-2 ~ ~3 ~2 ~2 ~4 prismarine");
		this.run(world, "execute at @a run setblock ~1 ~1 ~3 stone");
		context.waitTicks(15);
		context.takeScreenshot("sky_spread");
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(8);
		check(Mining.material().equals("Mithril") && Mining.blocks() >= 1, "the mined block should count, was " + Mining.material() + " " + Mining.blocks());

		this.run(world, "execute at @a run fill ~-2 ~ ~3 ~2 ~2 ~4 air");
		this.run(world, "execute at @a run setblock ~-2 ~ ~4 chest");
		context.waitTicks(60);
		check(Chests.count() == 0, "a chest that was not uncovered is not a treasure");
		this.say(world, "You uncovered a treasure chest!");
		this.run(world, "execute at @a run setblock ~1 ~ ~3 chest[facing=north]");
		context.waitTicks(5);
		check(Chests.count() == 1, "the treasure should be found, were " + Chests.count());
		this.run(world, "execute at @a align xyz run particle crit ~1.3 ~0.6 ~2.9 0 0 0 0 1");
		context.waitTicks(4);
		check(Chests.lockSeen(), "the lock should be seen");
		context.takeScreenshot("sky_chest");
		this.say(world, "CHEST LOCKPICKED");
		context.waitTicks(4);
		check(Chests.count() == 0, "an opened chest should be forgotten");
	}

	private static ItemStack item(Item item, String name, String... lore) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		if (lore.length > 0) stack.set(DataComponents.LORE, new ItemLore(List.of(lore).stream().<Component>map(Component::literal).toList()));
		return stack;
	}

	private void open(ClientGameTestContext context, TestSingleplayerContext world, String title, SimpleContainer items) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider(
				(id, inventory, _) -> new Menu(id, inventory.player, items), Component.literal(title))));
		context.waitTicks(12);
	}

	/** Remembers clicks, and like on SkyBlock nothing can be taken out. */
	private static class Menu extends ChestMenu {
		Menu(int id, Player player, Container items) {
			super(MenuType.GENERIC_9x6, id, player.getInventory(), items, 6);
		}

		@Override
		public void clicked(int slot, int button, ContainerInput input, Player player) {
			CLICKS.add(slot);
		}
	}

	private static SimpleContainer panes() {
		SimpleContainer items = new SimpleContainer(54);
		for (int i = 0; i < 54; i++) items.setItem(i, item(Items.BARRIER, " "));
		return items;
	}

	private void testMenus(ClientGameTestContext context, TestSingleplayerContext world) {
		SimpleContainer pets = panes();
		List<Item> heads = List.of(Items.DRAGON_HEAD, Items.HONEYCOMB, Items.MAGMA_CREAM, Items.WITHER_SKELETON_SKULL, Items.CREEPER_HEAD, Items.PIGLIN_HEAD, Items.BONE);
		List<String> names = List.of("Ender Dragon", "Bee", "Bal", "Wither Skeleton", "Scatha", "Elephant", "Wolf");

		for (int i = 0; i < heads.size(); i++) {
			pets.setItem(10 + i, item(heads.get(i), "\u00a77[Lvl " + (100 - i * 9) + "] \u00a76" + names.get(i), "", i == 2 ? "\u00a7cClick to despawn!" : "\u00a7eLeft-click to summon!"));
		}

		pets.setItem(49, item(Items.BARRIER, "\u00a7cClose"));
		pets.setItem(48, item(Items.ARROW, "\u00a7aGo Back"));
		this.open(context, world, "(1/2) Pets", pets);
		check(context.computeOnClient(client -> CardMenu.active(client.gui.screen())), "pets should be cards");
		context.takeScreenshot("sky_pets_grid");
		context.getInput().pressKey(InputConstants.KEY_2);
		context.waitTicks(4);
		check(CLICKS.equals(List.of(11)), "2 should click the second pet once, was " + CLICKS);

		for (int layout = 1; layout <= 2; layout++) {
			int wanted = layout;
			context.runOnClient(_ -> Modules.PET_LAYOUT.set(wanted));
			context.waitTicks(6);
			context.takeScreenshot("sky_pets_" + CardMenu.LAYOUTS.get(layout).toLowerCase());
		}

		// In one line of seven, the fourth is in the middle.
		CLICKS.clear();
		context.getInput().setCursorPos(427, 240);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(4);
		check(CLICKS.equals(List.of(13)), "a click should reach the slot once, was " + CLICKS);
		context.runOnClient(_ -> enable(Modules.CREAM_MODE, true));
		this.pause(context, 900);
		context.takeScreenshot("sky_pets_cream");
		context.runOnClient(_ -> enable(Modules.CREAM_MODE, false));
		this.pause(context, 600);
		int[] normal = context.computeOnClient(_ -> CardMenu.normalButton());
		context.getInput().setCursorPos(normal[0] * 2, normal[1] * 2);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(6);
		check(!context.computeOnClient(client -> CardMenu.active(client.gui.screen())), "the chest should be back");
		check(CLICKS.size() == 1, "the button is not a slot");
		context.takeScreenshot("sky_pets_normal");
		context.runOnClient(_ -> Modules.PET_LAYOUT.set(0));

		// The summoned pet has a picture now.
		this.tab(context, "Someone");
		this.say(world, "You summoned your Bee!");
		SimpleContainer loadouts = panes();
		List<List<Item>> sets = List.of(
				List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS),
				List.of(Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS),
				List.of(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS));

		for (int column = 0; column < sets.size(); column++) {
			for (int row = 0; row < sets.get(column).size(); row++) loadouts.setItem(row * 9 + column + 1, item(sets.get(column).get(row), "Piece"));
			loadouts.setItem(36 + column + 1, item(Items.SLIME_BALL, "Loadout " + (column + 1), "Left-click to equip!"));
		}

		loadouts.setItem(49, item(Items.BARRIER, "Close"));
		this.open(context, world, "(1/3) Loadouts", loadouts);
		context.takeScreenshot("sky_loadouts");
		CLICKS.clear();
		context.getInput().pressKey(InputConstants.KEY_3);
		context.waitTicks(4);
		check(CLICKS.equals(List.of(39)), "3 should click the third loadout, was " + CLICKS);

		SimpleContainer unknown = panes();
		unknown.setItem(13, item(Items.BONE, "Something new"));
		this.open(context, world, "Pets", unknown);
		check(!context.computeOnClient(client -> CardMenu.active(client.gui.screen())), "an unknown menu should stay normal");
		context.runOnClient(client -> client.player.closeContainer());
		context.waitTicks(5);
		check(!Pet.picture().isEmpty() && Pet.level() == 91, "the menu should teach us the pet, level was " + Pet.level());
		context.takeScreenshot("sky_pet_hud");
		context.runOnClient(_ -> enable(Modules.CREAM_MODE, true));
		this.pause(context, 900);
		context.takeScreenshot("sky_hud_cream");
		context.runOnClient(_ -> enable(Modules.CREAM_MODE, false));
	}

	private void testLooks(ClientGameTestContext context, TestSingleplayerContext world) {
		this.run(world, "execute at @a run fill ~-4 ~ ~1 ~4 ~3 ~5 air");
		this.run(world, "give @a diamond_sword");
		context.waitTicks(10);
		this.pickCategory(context, 1, "sky_menu_skyblock");
		this.pickCategory(context, 4, "sky_menu_looks");
		context.takeScreenshot("look_plain");

		context.runOnClient(_ -> {
			enable(Modules.CROSSHAIR, true);
			enable(Modules.HAND, true);
			Modules.CROSSHAIR_SIZE.set(300);
			Modules.HAND_SIZE.set(70);
			Modules.HAND_X.set(-20);
			Modules.HAND_Y.set(10);
		});
		context.waitTicks(4);
		context.takeScreenshot("look_hand_moved");
		context.runOnClient(client -> client.options.keyUse.setDown(true));
		context.waitTicks(4);
		context.takeScreenshot("look_block");
		context.runOnClient(client -> client.options.keyUse.setDown(false));

		// Slow, to catch it in the middle.
		context.runOnClient(_ -> {
			Modules.HAND_SIZE.set(100);
			Modules.HAND_X.set(0);
			Modules.HAND_Y.set(0);
			Modules.SWING_LENGTH.set(30);
		});

		for (int style : new int[] {2, 7, 9}) {
			context.runOnClient(_ -> Modules.SWING.set(style));
			this.pause(context, 1600);
			context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTick();
			this.pause(context, 450);
			context.takeScreenshot("look_swing_" + style);
		}

		context.runOnClient(client -> {
			enable(Modules.CAT, true);
			enable(Modules.HAND, false);
			client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
		});
		this.run(world, "execute as @a at @s run tp @s ~ ~ ~ 0 8");

		for (int style = 1; style <= 4; style++) {
			int ears = style;
			context.runOnClient(_ -> {
				Modules.EARS.set(ears);
				Modules.TAIL.set(Math.min(3, ears));
			});
			context.waitTicks(4);
			context.takeScreenshot("look_ears_" + style);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
			context.waitTicks(3);
			context.takeScreenshot("look_tail_" + style);
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		}

		context.runOnClient(_ -> {
			Modules.EARS.set(1);
			Modules.TAIL.set(1);
			Modules.AFK_DELAY.set(5);
		});
		this.pause(context, 7000);
		context.takeScreenshot("look_sitting");
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(3);
		context.takeScreenshot("look_sitting_back");
		context.runOnClient(client -> {
			enable(Modules.CAT, false);
			enable(Modules.CROSSHAIR, false);
			client.options.setCameraType(CameraType.FIRST_PERSON);
		});
	}

	private void pickCategory(ClientGameTestContext context, int index, String shot) {
		context.setScreen(() -> new MenuScreen(null));
		this.pause(context, 500);
		context.getInput().setCursorPos((5 + 50) * 2, (5 + 48 + index * 22) * 2);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.pause(context, 900);
		context.takeScreenshot(shot);
		context.setScreen(() -> null);
		context.waitTicks(3);
	}

	private static void enable(Module module, boolean on) {
		if (module.enabled() != on) module.toggle();
	}

	private void run(TestSingleplayerContext world, String command) {
		world.getServer().runCommand(command);
	}

	private void say(TestSingleplayerContext world, String text) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().sendSystemMessage(Component.literal(text)));
	}

	private void pause(ClientGameTestContext context, int millis) {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) context.waitTick();
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
