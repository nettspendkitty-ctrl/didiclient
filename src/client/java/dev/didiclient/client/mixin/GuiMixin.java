package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.DidiTitleScreen;
import dev.didiclient.client.gui.Theme;
import dev.didiclient.client.module.Modules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the theme about new frames, and swaps the vanilla title screen for ours, whichever way the game opens it. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void didiclient$newFrame(DeltaTracker delta, boolean renderLevel, boolean loaded, CallbackInfo ci) {
		Theme.newFrame();
	}

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen didiclient$replaceTitleScreen(Screen screen) {
		// Compare the exact class: other mods' title screens are left alone.
		if (screen != null && screen.getClass() == TitleScreen.class && Modules.TITLE_SCREEN.enabled()) {
			return new DidiTitleScreen();
		}

		return screen;
	}
}
