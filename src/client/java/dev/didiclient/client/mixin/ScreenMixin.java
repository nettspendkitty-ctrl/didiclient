package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.TitleBackdrop;
import dev.didiclient.client.gui.VanillaSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Puts the buddy's sky behind menus in place of the spinning panorama. */
@Mixin(Screen.class)
abstract class ScreenMixin {
	@Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
	private void didiclient$backdrop(GuiGraphicsExtractor graphics, float delta, CallbackInfo ci) {
		if (!VanillaSkin.active()) return;
		TitleBackdrop.drawDark(graphics, graphics.guiWidth(), graphics.guiHeight());
		ci.cancel();
	}

	@Inject(method = "extractBlurredBackground", at = @At("HEAD"), cancellable = true)
	private void didiclient$keepBackdropSharp(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		// With a world behind the menu, the blur is still wanted.
		if (VanillaSkin.active() && Minecraft.getInstance().level == null) ci.cancel();
	}
}
