package dev.didiclient.client.mixin;

import dev.didiclient.client.gui.HudSkin;
import dev.didiclient.client.module.Modules;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The green level number above the bar. It moves up a little, out of the buddy's way. */
@Mixin(ContextualBar.class)
interface ContextualBarMixin {
	@Inject(method = "extractExperienceLevel", at = @At("HEAD"))
	private static void didiclient$raise(GuiGraphicsExtractor graphics, Font font, int level, CallbackInfo ci) {
		graphics.pose().pushMatrix();
		if (Modules.XP_BAR.enabled()) graphics.pose().translate(0, -4);
	}

	@Inject(method = "extractExperienceLevel", at = @At("RETURN"))
	private static void didiclient$lower(GuiGraphicsExtractor graphics, Font font, int level, CallbackInfo ci) {
		graphics.pose().popMatrix();
	}

	@ModifyConstant(method = "extractExperienceLevel", constant = @Constant(intValue = 0xFF80FF20))
	private static int didiclient$level(int color) {
		return HudSkin.level(color);
	}
}
