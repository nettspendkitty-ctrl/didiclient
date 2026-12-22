package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.Ink;
import net.minecraft.client.gui.components.TextCursorUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The blinking line in text fields. It is drawn as a rectangle, so it needs its own ink. */
@Mixin(TextCursorUtils.class)
abstract class TextCursorUtilsMixin {
	@ModifyVariable(method = "extractInsertCursor", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private static int didiclient$color(int color) {
		return Ink.dark() ? Ink.color(color) : color;
	}
}
