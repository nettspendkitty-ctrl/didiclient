package dev.didiclient.test;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.skyblock.SkyBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Copies the sidebar and action bar of Hypixel SkyBlock in a normal world, and checks what the dashboard makes of it. */
public class DashboardTest implements FabricClientGameTest {
	private double purse = 1_000_000;
	private double farmed = 10_000;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitForScreen(DidiTitleScreen.class);
		context.getInput().resizeWindow(854, 480);
		context.setScreen(() -> MenuScreen.open(new DidiTitleScreen()));
		this.pause(context, 900);
		context.takeScreenshot("dash_empty");
		context.setScreen(DidiTitleScreen::new);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			this.run(world, "gamerule send_command_feedback false");
			this.run(world, "scoreboard objectives add side dummy {\"text\":\"SKYBLOCK\",\"color\":\"yellow\"}");
			this.run(world, "scoreboard objectives setdisplay sidebar side");
			this.run(world, "team add place");
			this.run(world, "team modify place prefix \" \u23e3 The Garden\"");
			this.run(world, "team join place \u00a7a");
			this.run(world, "scoreboard players set \u00a7a side 3");
			this.run(world, "team add coins");
			this.run(world, "team join coins \u00a7b");
			this.setPurse(world);
			this.run(world, "scoreboard players set \u00a7b side 2");
			context.waitTicks(25);
			check(SkyBlock.purse() == 1_000_000, "the purse should be read, was " + SkyBlock.purse());
			check(SkyBlock.session().coins() == 0, "what you already had is not income");
			check(SkyBlock.place().equals("The Garden"), "the place should be read, was " + SkyBlock.place());

			// The first message has no total to compare with, so its own amount counts.
			this.farm(world, 40);
			context.waitTicks(3);
			check(SkyBlock.session().xp() == 40, "the first gain should count once, was " + SkyBlock.session().xp());
			// One message of the two never arrived, but the total knows about both.
			this.farmed += 40;
			this.farm(world, 40);
			// The game shows the same text again and again.
			this.bar(world, 40);
			context.waitTicks(3);
			check(SkyBlock.session().xp() == 120, "gains should follow the total, was " + SkyBlock.session().xp());

			this.purse -= 50_000; // Shopping is not a loss of income.
			this.setPurse(world);
			context.waitTicks(25);
			check(SkyBlock.session().coins() == 0, "spending should not count");

			this.purse += 5_000_000;
			this.run(world, "tellraw @a {\"text\":\"You have withdrawn 5M coins! You now have 10M coins in your account!\",\"color\":\"green\"}");
			this.setPurse(world);
			context.waitTicks(25);
			check(SkyBlock.session().coins() == 0, "coins from the bank should not count, was " + SkyBlock.session().coins());
			this.purse += 5_000_000;
			this.setPurse(world);
			context.waitTicks(15);
			this.run(world, "tellraw @a \"You have withdrawn 5M coins! You now have 5M coins in your account!\"");
			context.waitTicks(3);
			check(SkyBlock.session().coins() == 0, "also when the message comes late, was " + SkyBlock.session().coins());
			context.runOnClient(_ -> {
				SkyBlock.skip(6_000);
				SkyBlock.reset();
			});

			double earned = 0;
			double gained = 0;

			for (int i = 0; i < 30; i++) {
				double coins = 9_000 + 5_000 * Math.sin(i * 0.5) + i * 200;
				coins = Math.round(coins);
				double xp = 900 + Math.round(400 * Math.cos(i * 0.4));
				this.purse += coins;
				earned += coins;
				gained += xp;
				this.setPurse(world);
				this.farm(world, xp);
				context.waitTicks(12);
				context.runOnClient(_ -> SkyBlock.skip(24_400));
			}

			context.waitTicks(12);
			var session = SkyBlock.session();
			check(Math.abs(session.coins() - earned) < 1, "earned " + earned + " but counted " + session.coins());
			check(Math.abs(session.xp() - gained) < 1, "gained " + gained + " but counted " + session.xp());
			double hours = session.active() / 3_600_000.0;
			check(hours > 0.19 && hours < 0.23, "about 12.5 minutes should have passed, was " + hours + " hours");
			check(Math.abs(session.coinsPerHour() - earned / hours) < 1, "coins per hour are off: " + session.coinsPerHour());

			context.setScreen(() -> MenuScreen.open(null));
			this.pause(context, 1500);
			context.takeScreenshot("dash_coins");
			this.click(context, 213 - 190 + 230, 120 - 113 + 44); // XP/h
			this.pause(context, 1500);
			context.takeScreenshot("dash_xp");
			context.runOnClient(_ -> Modules.CREAM_MODE.toggle());
			this.pause(context, 900);
			context.takeScreenshot("dash_cream");
			context.runOnClient(_ -> {
				Modules.CREAM_MODE.toggle();
				Modules.DROPDOWN.toggle();
			});
			this.pause(context, 1500);
			context.takeScreenshot("dash_dropdown");

			// Nothing coming in stops the clock.
			for (int i = 0; i < 8; i++) {
				context.runOnClient(_ -> SkyBlock.skip(25_000));
				context.waitTicks(11);
			}

			check(SkyBlock.state().equals("Paused"), "should pause without income, was " + SkyBlock.state());
			long active = SkyBlock.session().active();
			context.runOnClient(_ -> SkyBlock.skip(25_000));
			context.waitTicks(11);
			check(SkyBlock.session().active() == active, "the clock should stand still");
			this.click(context, 80, 100); // Reset, in the panel
			check(SkyBlock.session().coins() == 0 && SkyBlock.session().active() == 0, "reset should start over");
			context.runOnClient(_ -> Modules.DROPDOWN.toggle());
			context.waitTicks(3);
			context.setScreen(() -> null);
		}

		context.waitTicks(15);
		check(SkyBlock.state().equals("Not on SkyBlock"), "should notice that you left");
		context.setScreen(DidiTitleScreen::new);
	}

	private void run(TestSingleplayerContext world, String command) {
		world.getServer().runCommand(command);
	}

	private void setPurse(TestSingleplayerContext world) {
		// Hypixel puts an odd symbol in the middle of its lines.
		String text = String.format("%,d", (long) this.purse);
		this.run(world, "team modify coins prefix \"Purse: \u00a76" + text.charAt(0) + "\ud83c\udf6b" + text.substring(1) + "\"");
	}

	private void farm(TestSingleplayerContext world, double xp) {
		this.farmed += xp;
		this.bar(world, xp);
	}

	private void bar(TestSingleplayerContext world, double xp) {
		this.run(world, String.format("title @a actionbar \"\u00a7c1,250/1,250\u2764     \u00a73+%,d Farming (%,d/100,000)     \u00a7b300/300\u270e Mana\"", (long) xp, (long) this.farmed));
	}

	private void click(ClientGameTestContext context, int x, int y) {
		context.getInput().setCursorPos(x * 2, y * 2);
		context.waitTick();
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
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
