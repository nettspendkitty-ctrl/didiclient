package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Swaps the vanilla title screen for ours, whichever way the game opens it. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen didiclient$replaceTitleScreen(Screen screen) {
		// Compare the exact class: other mods' title screens are left alone.
		if (screen != null && screen.getClass() == TitleScreen.class && Modules.TITLE_SCREEN.enabled()) {
			return new DidiTitleScreen();
		}

		return screen;
	}
}
