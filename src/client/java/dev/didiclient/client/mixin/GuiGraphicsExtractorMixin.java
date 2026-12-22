package dev.didiclient.client.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.didiclient.client.gui.HotbarSkin;
import dev.didiclient.client.gui.HudSkin;
import dev.didiclient.client.gui.Ink;
import dev.didiclient.client.gui.InventorySkin;
import dev.didiclient.client.gui.VanillaSkin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every other overload ends up in one of these methods. */
@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsExtractorMixin {
	@Unique private boolean didiclient$ink;

	@Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
			at = @At("HEAD"), cancellable = true)
	private void didiclient$sprite(RenderPipeline pipeline, Identifier id, int x, int y, int w, int h, int color, CallbackInfo ci) {
		if (!id.getNamespace().equals("minecraft")) return;
		GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
		boolean ours = id.getPath().startsWith("hud/")
				? HotbarSkin.sprite(self, id, x, y, color) || HudSkin.sprite(self, id, x, y, w, color)
				: VanillaSkin.sprite(self, id, x, y, w, h, color) || InventorySkin.sprite(self, id, x, y, w, h, color);
		if (ours) ci.cancel();
	}

	@Inject(method = "blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",
			at = @At("HEAD"), cancellable = true)
	private void didiclient$spritePart(RenderPipeline pipeline, Identifier id, int spriteW, int spriteH, int u, int v,
			int x, int y, int w, int h, int color, CallbackInfo ci) {
		if (!id.getNamespace().equals("minecraft")) return;
		GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
		boolean ours = id.getPath().startsWith("hud/") ? HudSkin.spritePart(self, id, x, y, w, color)
				: InventorySkin.spritePart(self, id, spriteW, spriteH, u, v, x, y, w, h, color);
		if (ours) ci.cancel();
	}

	@Inject(method = "blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",
			at = @At("HEAD"), cancellable = true)
	private void didiclient$texture(RenderPipeline pipeline, Identifier id, int x, int y, float u, float v, int w, int h,
			int regionWidth, int regionHeight, int textureWidth, int textureHeight, int color, CallbackInfo ci) {
		GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;

		if (VanillaSkin.texture(self, id, x, y, w, h)
				|| InventorySkin.texture(self, id, x, y, u, v, w, h, regionWidth, regionHeight, textureWidth, textureHeight, color)) {
			ci.cancel();
		}
	}

	@Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("HEAD"))
	private void didiclient$countStarted(Font font, ItemStack item, int x, int y, String count, CallbackInfo ci) {
		this.didiclient$ink = Ink.pause();
	}

	@Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("RETURN"))
	private void didiclient$countStopped(Font font, ItemStack item, int x, int y, String count, CallbackInfo ci) {
		Ink.resume(this.didiclient$ink);
	}

	@ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int didiclient$label(int color) {
		return InventorySkin.label(color);
	}
}
