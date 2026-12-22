package dev.didiclient.test.mixin;

import dev.didiclient.test.BenchTest;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiTimerMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void didiclient$start(DeltaTracker delta, boolean a, boolean b, CallbackInfo ci) {
		BenchTest.guiStarted();
	}

	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void didiclient$stop(DeltaTracker delta, boolean a, boolean b, CallbackInfo ci) {
		BenchTest.guiStopped();
	}
}
