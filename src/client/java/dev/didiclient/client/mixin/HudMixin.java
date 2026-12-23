package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.HotbarSkin;
import dev.didiclient.client.module.Modules;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sizes the crosshair, and lifts the hotbar with everything on it a little, so the buddy's feet fit underneath. */
@Mixin(Hud.class)
abstract class HudMixin {
	@Inject(method = "extractCrosshair", at = @At("HEAD"))
	private void didiclient$sizeCrosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		float size = Modules.CROSSHAIR.enabled() ? Modules.CROSSHAIR_SIZE.get() / 100f : 1;
		graphics.pose().pushMatrix();
		graphics.pose().translate(graphics.guiWidth() / 2f, graphics.guiHeight() / 2f);
		graphics.pose().scale(size);
		graphics.pose().translate(-graphics.guiWidth() / 2f, -graphics.guiHeight() / 2f);
	}

	@Inject(method = "extractCrosshair", at = @At("RETURN"))
	private void didiclient$crosshairDone(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	@Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"))
	private void didiclient$lift(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(0, -HotbarSkin.lift());
	}

	@Inject(method = "extractHotbarAndDecorations", at = @At("RETURN"))
	private void didiclient$drop(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
		graphics.pose().popMatrix();
	}
}
