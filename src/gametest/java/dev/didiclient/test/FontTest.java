package dev.didiclient.test;

import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.MenuScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.resources.Identifier;

/** Switches between texture packs with their own fonts while the game runs. The packs are in resourcepacks. */
public class FontTest implements ClientModInitializer, FabricClientGameTest {
	private static final String MOD_ID = "didiclient-test";

	@Override
	public void onInitializeClient() {
		var mod = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow();

		for (String pack : List.of("hd_bitmap", "hd_ttf", "wide")) {
			if (!ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath(MOD_ID, pack), mod, PackActivationType.NORMAL)) {
				throw new AssertionError("missing test pack " + pack);
			}
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		context.waitForScreen(DidiTitleScreen.class);
		List<String> original = context.computeOnClient(client -> List.copyOf(client.getResourcePackRepository().getSelectedIds()));
		int plain = this.width(context);

		this.shots(context, "none");
		this.use(context, original, "hd_bitmap");
		check(this.width(context) != plain, "the bitmap pack should change the font");
		this.shots(context, "hd_bitmap");
		this.use(context, original, "hd_ttf");
		check(this.width(context) != plain, "the TTF pack should change the font");
		this.shots(context, "hd_ttf");
		// Takes its TTF file from the pack above.
		this.use(context, original, "hd_ttf", "wide");
		check(this.width(context) > plain * 3 / 2, "the wide pack should be wide");
		this.shots(context, "wide");

		// Changing packs with the menu open must not leave it on the old font.
		context.setScreen(() -> new MenuScreen(new DidiTitleScreen()));
		this.use(context, original);
		check(this.width(context) == plain, "the normal font should be back");
		context.setScreen(DidiTitleScreen::new);
	}

	private int width(ClientGameTestContext context) {
		return context.computeOnClient(client -> client.font.width("Didi Client"));
	}

	private void use(ClientGameTestContext context, List<String> original, String... packs) {
		List<String> ids = new ArrayList<>(original);
		for (String pack : packs) ids.add(MOD_ID + ":" + pack);

		CompletableFuture<Void> reload = context.computeOnClient(client -> {
			client.getResourcePackRepository().setSelected(ids);
			check(client.getResourcePackRepository().getSelectedIds().containsAll(ids), "packs should be available: " + ids);
			return client.reloadResourcePacks();
		});
		context.waitFor(client -> reload.isDone() && client.gui.overlay() == null, 1200);
	}

	private void shots(ClientGameTestContext context, String pack) {
		for (int[] size : new int[][] {{854, 480}, {1280, 720}}) {
			context.getInput().resizeWindow(size[0], size[1]);
			context.waitTicks(2);
			String name = "pack_" + pack + "_" + size[1] + "_";
			context.setScreen(DidiTitleScreen::new);
			this.pause(context, 1500);
			context.takeScreenshot(name + "title");
			context.setScreen(() -> new MenuScreen(new DidiTitleScreen()));
			this.pause(context, 900);
			context.takeScreenshot(name + "menu");
			context.setScreen(() -> new OptionsScreen(new DidiTitleScreen(), Minecraft.getInstance().options));
			this.pause(context, 300);
			context.takeScreenshot(name + "options");
		}
	}

	private void pause(ClientGameTestContext context, int millis) {
		long end = System.currentTimeMillis() + millis;
		while (System.currentTimeMillis() < end) context.waitTick();
	}

	private static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
}
