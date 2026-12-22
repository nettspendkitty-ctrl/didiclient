package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.VanillaSkin;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(AbstractSelectionList.class)
abstract class AbstractSelectionListMixin {
	private static final String FILL = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V";

	@ModifyArg(method = "extractSelection", at = @At(value = "INVOKE", target = FILL, ordinal = 0), index = 4)
	private int didiclient$selectionOutline(int color) {
		return VanillaSkin.selection(color, true);
	}

	@ModifyArg(method = "extractSelection", at = @At(value = "INVOKE", target = FILL, ordinal = 1), index = 4)
	private int didiclient$selectionInside(int color) {
		return VanillaSkin.selection(color, false);
	}
}
