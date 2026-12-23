package dev.didiclient.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.didiclient.client.gui.CardMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shows the pets and loadouts of SkyBlock as cards. */
@Mixin(AbstractContainerScreen.class)
abstract class CardMenuMixin extends Screen {
	@Shadow protected Slot hoveredSlot;

	private CardMenuMixin(Component title) {
		super(title);
	}

	@Shadow
	protected abstract void slotClicked(Slot slot, int slotId, int button, ContainerInput input);

	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void didiclient$read(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		CardMenu.update((AbstractContainerScreen<?>) (Object) this);
	}

	@Inject(method = "extractContents", at = @At("HEAD"), cancellable = true)
	private void didiclient$cards(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (!CardMenu.active(this)) return;
		// For the tooltip.
		this.hoveredSlot = CardMenu.slotAt(mouseX, mouseY, this.width, this.height);
		CardMenu.draw(g, this.width, this.height, mouseX, mouseY);
		ci.cancel();
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void didiclient$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (!CardMenu.active(this)) return;
		cir.setReturnValue(true);
		if (CardMenu.toNormal(event.x(), event.y(), this.width)) return;
		Slot slot = CardMenu.slotAt(event.x(), event.y(), this.width, this.height);
		if (slot != null && event.button() <= InputConstants.MOUSE_BUTTON_RIGHT) this.slotClicked(slot, slot.index, event.button(), ContainerInput.PICKUP);
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
	private void didiclient$release(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (CardMenu.active(this)) cir.setReturnValue(true);
	}

	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
	private void didiclient$drag(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
		if (CardMenu.active(this)) cir.setReturnValue(true);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void didiclient$number(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
		if (!CardMenu.active(this)) return;
		int number = event.key() - InputConstants.KEY_1 + 1;
		if (number < 1 || number > 9) return;
		// Never the normal use of these keys, which would move the item under the mouse.
		cir.setReturnValue(true);
		Slot slot = CardMenu.numbered(number);
		if (slot != null) this.slotClicked(slot, slot.index, InputConstants.MOUSE_BUTTON_LEFT, ContainerInput.PICKUP);
	}
}
