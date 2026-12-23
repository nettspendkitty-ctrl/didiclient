package dev.didiclient.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.didiclient.client.gui.BuddyBurst;
import dev.didiclient.client.gui.CardMenu;
import dev.didiclient.client.gui.HudEditScreen;
import dev.didiclient.client.gui.InventorySkin;
import dev.didiclient.client.gui.MenuScreen;
import dev.didiclient.client.hud.HudModule;
import dev.didiclient.client.looks.CatLayer;
import dev.didiclient.client.module.Module;
import dev.didiclient.client.module.Modules;
import dev.didiclient.client.skyblock.SkyBlock;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DidiClient implements ClientModInitializer {
	/** Set by /didi. The chat closes itself after a command, so the menu has to wait for the tick to end. */
	private boolean menuRequested;

	public static final String MOD_ID = "didiclient";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitializeClient() {
		Config.load();
		BuddyBurst.register();
		SkyBlock.register();
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((_, renderer, helper, _) -> {
			if (renderer instanceof AvatarRenderer<?> player) helper.register(new CatLayer(player));
		});
		// Minecraft only selects a cursor when it changes, so the first one is up to us.
		ClientLifecycleEvents.CLIENT_STARTED.register(_ -> {
			CursorType.DEFAULT.select();
			InventorySkin.prepare();
		});

		KeyMapping openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.didiclient.open_menu",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_RSHIFT,
				KeyMapping.Category.register(id("main"))));

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, _) ->
				dispatcher.register(ClientCommands.literal("didi").executes(_ -> {
					this.menuRequested = true;
					return 1;
				})));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			CatLayer.tick(client);

			while (openMenu.consumeClick()) {
				this.menuRequested = true;
			}

			if (this.menuRequested) {
				this.menuRequested = false;
				client.gui.setScreen(MenuScreen.open(null));
			}
		});

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), (graphics, delta) -> {
			// The editor draws the modules itself, so they can be dragged. Cards need a calm background.
			if (Minecraft.getInstance().gui.screen() instanceof HudEditScreen || CardMenu.active(Minecraft.getInstance().gui.screen())) return;

			for (Module module : Modules.ALL) {
				if (module instanceof HudModule hud && hud.enabled()) hud.renderAt(graphics);
			}
		});
	}
}
