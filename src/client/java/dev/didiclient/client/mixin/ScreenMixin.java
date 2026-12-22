package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.Ink;
import dev.didiclient.client.gui.TitleBackdrop;
import dev.didiclient.client.gui.VanillaSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the ink where a screen begins and ends, and puts the buddy's sky behind menus in place of the spinning panorama. */
@Mixin(Screen.class)
abstract class ScreenMixin {
	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
	private void didiclient$start(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Ink.screenStarted((Screen) (Object) this);
	}

	@Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("RETURN"))
	private void didiclient$stop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		Ink.screenStopped();
	}

	@Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true)
	private void didiclient$shade(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (VanillaSkin.shade(graphics)) ci.cancel();
	}

	@Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
	private void didiclient$backdrop(GuiGraphicsExtractor graphics, float delta, CallbackInfo ci) {
		if (!VanillaSkin.active()) return;
		TitleBackdrop.draw(graphics, graphics.guiWidth(), graphics.guiHeight());
		ci.cancel();
	}

	@Inject(method = "extractBlurredBackground", at = @At("HEAD"), cancellable = true)
	private void didiclient$keepBackdropSharp(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		// With a world behind the menu, the blur is still wanted.
		if (VanillaSkin.active() && Minecraft.getInstance().level == null) ci.cancel();
	}
}
