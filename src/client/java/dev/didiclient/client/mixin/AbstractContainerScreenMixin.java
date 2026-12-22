package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.InventorySkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sits a buddy on top of the panel. The creative inventory has tabs there instead. */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	@Shadow protected int leftPos;
	@Shadow protected int topPos;
	@Shadow @Final protected int imageWidth;

	@Inject(method = "extractContents", at = @At("HEAD"))
	private void didiclient$buddy(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof CreativeModeInventoryScreen) return;
		InventorySkin.buddy(graphics, (Screen) (Object) this, this.leftPos, this.topPos, this.imageWidth, mouseX, mouseY);
	}
}
