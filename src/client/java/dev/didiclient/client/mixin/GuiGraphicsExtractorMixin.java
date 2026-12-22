package dev.didiclient.client.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.didiclient.client.gui.VanillaSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every other overload ends up in one of these two methods. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin {
	@Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
			at = @At("HEAD"), cancellable = true)
	private void didiclient$sprite(RenderPipeline pipeline, Identifier id, int x, int y, int w, int h, int color, CallbackInfo ci) {
		if (VanillaSkin.sprite((GuiGraphicsExtractor) (Object) this, id, x, y, w, h, color)) ci.cancel();
	}

	@Inject(method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",
			at = @At("HEAD"), cancellable = true)
	private void didiclient$texture(RenderPipeline pipeline, Identifier id, int x, int y, float u, float v, int w, int h,
			int regionWidth, int regionHeight, int textureWidth, int textureHeight, int color, CallbackInfo ci) {
		if (VanillaSkin.texture((GuiGraphicsExtractor) (Object) this, id, x, y, w, h)) ci.cancel();
	}
}
