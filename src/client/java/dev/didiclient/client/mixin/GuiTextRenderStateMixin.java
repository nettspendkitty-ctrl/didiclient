package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.Ink;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** All text ends up here. On cream backgrounds it turns dark and loses its shadow. */
@Mixin(GuiTextRenderState.class)
abstract class GuiTextRenderStateMixin {
	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
	private static FormattedCharSequence didiclient$text(FormattedCharSequence text) {
		return Ink.dark() ? Ink.text(text) : text;
	}

	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private static int didiclient$color(int color) {
		return Ink.dark() ? Ink.color(color) : color;
	}

	@ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static boolean didiclient$shadow(boolean shadow) {
		return shadow && !Ink.dark();
	}
}
