package dev.didiclient.test;

import com.sun.management.ThreadMXBean;
import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.inventory.MenuType;

/**
 * Measures what the mod costs. Not part of the normal tests: swap it into fabric.mod.json to run it.
 * Frames are drawn back to back with the mod off and on by turns, so both see the same machine.
 */
public class BenchTest implements FabricClientGameTest {
	private static final int ROUNDS = 4;
	private static final int FRAMES = 50;
	private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

	/** Set BENCH_THEME=off to see how long screens take to open in plain Minecraft. */
	private static final boolean THEME = !"off".equals(System.getenv("BENCH_THEME"));

	public static boolean running;
	private static long started;
	private static long gui;
	private static int pieces;

	public static void guiStarted() {
		started = System.nanoTime();
	}

	public static void guiStopped() {
		gui += System.nanoTime() - started;
	}

	public static void count(GuiRenderState state) {
		pieces = 0;
		state.forEachElement(_ -> pieces++, GuiRenderState.TraverseRange.ALL);
	}

	/** Every number is for one frame. Times are in microseconds. */
	private static final class Samples {
		private final List<Double> frame = new ArrayList<>();
		private final List<Double> gui = new ArrayList<>();
		private final List<Double> memory = new ArrayList<>();
		private int pieces;

		private static double at(List<Double> values, double part) {
			double[] sorted = values.stream().mapToDouble(d -> d).toArray();
			Arrays.sort(sorted);
			return sorted[(int) Math.min(sorted.length - 1, sorted.length * part)];
		}

		private String line() {
			return "gui_us=%.0f gui_p99=%.0f frame_us=%.0f fps=%.0f low1=%.0f pieces=%d kb=%.0f".formatted(at(this.gui, 0.5), at(this.gui, 0.99),
					at(this.frame, 0.5), 1e6 / at(this.frame, 0.5), 1e6 / at(this.frame, 0.99), this.pieces, at(this.memory, 0.5));
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		running = true;
		context.getInput().resizeWindow(854, 480);
		context.runOnClient(client -> {
			client.options.enableVsync().set(false);
			client.options.framerateLimit().set(260);
			client.options.renderDistance().set(2);
			client.options.chatVisibility().set(ChatVisiblity.HIDDEN);
		});
		context.waitTicks(20);
		measure(context, "title", DidiTitleScreen::new);

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();

			for (String command : List.of("gamerule natural_health_regeneration false", "give @a diamond_sword", "give @a grass_block 64",
					"give @a crafting_table 5", "item replace entity @a armor.head with iron_helmet", "xp set @a 7 levels", "xp set @a 11 points")) {
				world.getServer().runCommand(command);
			}

			context.waitTicks(40);
			context.runOnClient(client -> client.gui.toastManager().clear());

			if (!THEME) context.runOnClient(_ -> Modules.ALL.forEach(module -> set(module, false)));

			// Before anything else has warmed the pictures up.
			Map<String, Supplier<Screen>> screens = new LinkedHashMap<>();
			screens.put("inventory", () -> new InventoryScreen(Minecraft.getInstance().player));
			screens.put("menu", () -> new MenuScreen(null));
			screens.forEach((name, screen) -> firstOpen(context, name, () -> Minecraft.getInstance().gui.setScreen(screen.get())));
			firstOpen(context, "chest", () -> open(MenuType.GENERIC_9x3));
			firstOpen(context, "furnace", () -> open(MenuType.FURNACE));
			firstOpen(context, "brewing", () -> open(MenuType.BREWING_STAND));

			context.setScreen(() -> null);
			if (!THEME) return;
			measure(context, "hud", () -> null);
			screens.forEach((name, screen) -> measure(context, name, screen));
			context.runOnClient(_ -> open(MenuType.GENERIC_9x6));
			measure(context, "double_chest", null);
			context.setScreen(() -> null);
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			measure(context, "creative", () -> new CreativeModeInventoryScreen(Minecraft.getInstance().player,
					Minecraft.getInstance().player.connection.enabledFeatures(), false));
			context.setScreen(() -> null);
		}
	}

	private static void open(MenuType<?> type) {
		MenuScreens.create(type, Minecraft.getInstance(), 99, Component.literal("Box"));
	}

	private static void firstOpen(ClientGameTestContext context, String name, Runnable open) {
		context.runOnClient(client -> {
			frames(client, null, 30);
			Samples usual = new Samples();
			frames(client, usual, 30);
			long before = System.nanoTime();
			open.run();
			double opening = (System.nanoTime() - before) / 1000.0;
			Samples first = new Samples();
			frames(client, first, 20);
			System.out.printf("BENCH open_%s worst_frame_us=%.0f gui_us=%.0f usual_us=%.0f%n", name, opening + Samples.at(first.frame, 1),
					Samples.at(first.gui, 1), Samples.at(usual.frame, 0.5));
		});
		context.waitTicks(2);
	}

	private static void measure(ClientGameTestContext context, String name, Supplier<Screen> screen) {
		if (screen != null) context.setScreen(screen::get);
		context.waitTicks(10);
		Samples off = new Samples();
		Samples on = new Samples();
		Map<Module, Boolean> wanted = new LinkedHashMap<>();
		for (Module module : Modules.ALL) wanted.put(module, module.enabled());

		for (int round = 0; round < ROUNDS; round++) {
			context.runOnClient(client -> {
				wanted.forEach((module, _) -> set(module, false));
				frames(client, null, 10);
				frames(client, off, FRAMES);
				wanted.forEach(BenchTest::set);
				frames(client, null, 10);
				frames(client, on, FRAMES);
			});
			context.waitTicks(2);
		}

		System.out.println("BENCH " + name + " off " + off.line());
		System.out.println("BENCH " + name + " on  " + on.line());
	}

	private static void set(Module module, boolean on) {
		if (module.enabled() != on) module.toggle();
	}

	private static void frames(Minecraft client, Samples samples, int count) {
		for (int i = 0; i < count; i++) {
			gui = 0;
			long memory = THREADS.getCurrentThreadAllocatedBytes();
			long before = System.nanoTime();
			client.renderFrame(true);
			long time = System.nanoTime() - before;
			if (samples == null) continue;
			samples.frame.add(time / 1000.0);
			samples.gui.add(gui / 1000.0);
			samples.memory.add((THREADS.getCurrentThreadAllocatedBytes() - memory) / 1024.0);
			samples.pieces = pieces;
		}
	}
}
