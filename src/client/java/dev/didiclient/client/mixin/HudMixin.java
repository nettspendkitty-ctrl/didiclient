package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.HotbarSkin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lifts the hotbar, the bars and the icons a little, so the buddy's feet fit underneath. */
@Mixin(Hud.class)
abstract class HudMixin {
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
