package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.Fonts;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FontDescription;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Both drawing and measuring look their letters up here, so text always fits its new font. */
@Mixin(Font.class)
abstract class FontMixin {
	@ModifyVariable(method = "getGlyphSource", at = @At("HEAD"), argsOnly = true)
	private FontDescription didiclient$pickedFont(FontDescription font) {
		return Fonts.replace(font);
	}
}
