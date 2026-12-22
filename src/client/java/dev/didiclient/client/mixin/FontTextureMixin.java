package dev.didiclient.client.mixin;

import com.mojang.blaze3d.systems.SamplerCache;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.minecraft.client.gui.font.FontTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Smooths letters that are drawn smaller than their picture, as high resolution fonts from texture packs are.
 * Minecraft skips pixels there, which makes them jagged. Letters drawn at full size or larger stay sharp.
 */
@Mixin(FontTexture.class)
abstract class FontTextureMixin {
	@Redirect(method = "<init>", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/systems/SamplerCache;getRepeat(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"))
	private GpuSampler didiclient$smoothWhenShrunk(SamplerCache samplers, FilterMode filter) {
		return samplers.getSampler(AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.LINEAR, FilterMode.NEAREST, false);
	}
}
