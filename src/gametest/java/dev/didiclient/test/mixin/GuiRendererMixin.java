package dev.didiclient.test.mixin;

import dev.didiclient.test.BenchTest;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
	@Shadow @Final GuiRenderState renderState;

	@Inject(method = "render", at = @At("HEAD"))
	private void didiclient$start(CallbackInfo ci) {
		BenchTest.count(this.renderState);
		BenchTest.guiStarted();
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void didiclient$stop(CallbackInfo ci) {
		BenchTest.guiStopped();
	}
}
