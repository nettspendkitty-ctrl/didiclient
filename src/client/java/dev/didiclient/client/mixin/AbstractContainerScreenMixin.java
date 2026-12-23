package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.CardMenu;
import dev.didiclient.client.gui.ContainerPanel;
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

/** Walks a buddy around the panel. The creative inventory has tabs in the way. */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin implements ContainerPanel {
	@Shadow protected int leftPos;
	@Shadow protected int topPos;
	@Shadow @Final protected int imageWidth;
	@Shadow @Final protected int imageHeight;

	@Inject(method = "extractContents", at = @At("HEAD"))
	private void didiclient$buddy(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if ((Object) this instanceof CreativeModeInventoryScreen || CardMenu.active((Screen) (Object) this)) return;
		InventorySkin.buddy(graphics, (Screen) (Object) this, this.leftPos, this.topPos, this.imageWidth, this.imageHeight);
	}

	@Override
	public int didiclient$left() {
		return this.leftPos;
	}

	@Override
	public int didiclient$top() {
		return this.topPos;
	}

	@Override
	public int didiclient$width() {
		return this.imageWidth;
	}

	@Override
	public int didiclient$height() {
		return this.imageHeight;
	}
}
