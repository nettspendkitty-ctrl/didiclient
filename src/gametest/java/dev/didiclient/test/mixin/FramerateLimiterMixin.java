package dev.didiclient.test.mixin;

import dev.didiclient.test.BenchTest;
import net.minecraft.client.FramerateLimiter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft slows down when nobody touches the mouse, which would hide what a frame really costs. */
@Mixin(FramerateLimiter.class)
abstract class FramerateLimiterMixin {
	@Inject(method = "limitDisplayFPS", at = @At("HEAD"), cancellable = true)
	private static void didiclient$fullSpeed(int limit, CallbackInfo ci) {
		if (BenchTest.running) ci.cancel();
	}
}
