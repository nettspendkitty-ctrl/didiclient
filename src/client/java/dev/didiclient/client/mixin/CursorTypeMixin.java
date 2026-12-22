package dev.didiclient.client.mixin;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.didiclient.client.gui.BuddyCursor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows the buddy in place of the arrow and hand. Text and resize cursors stay as they are. */
@Mixin(CursorType.class)
abstract class CursorTypeMixin {
	@Inject(method = "select", at = @At("HEAD"), cancellable = true)
	private void didiclient$selectBuddy(CallbackInfo ci) {
		Object self = this;

		if ((self == CursorType.DEFAULT || self == CursorTypes.ARROW || self == CursorTypes.POINTING_HAND) && BuddyCursor.select()) {
			ci.cancel();
		} else {
			BuddyCursor.hidden();
		}
	}
}
