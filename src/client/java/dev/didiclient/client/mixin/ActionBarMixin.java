package dev.didiclient.client.mixin;

import dev.didiclient.client.skyblock.SkyBlock;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Servers have two ways to write above the hotbar, and both end up here. */
@Mixin(Hud.class)
abstract class ActionBarMixin {
	@Inject(method = "setOverlayMessage", at = @At("HEAD"))
	private void didiclient$read(Component message, boolean animateColor, CallbackInfo ci) {
		SkyBlock.actionBar(message);
	}
}
