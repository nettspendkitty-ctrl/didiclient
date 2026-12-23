package dev.didiclient.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.didiclient.client.looks.Hand;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Changes how the hand is drawn. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandMixin {
	@ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private float didiclient$swing(float swing, PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands, float delta, float xRot,
			InteractionHand hand, float same, ItemStack item) {
		return Hand.swing(swing, hand, item);
	}

	@ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float didiclient$lowered(float lowered) {
		return Hand.lowered(lowered);
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
	private void didiclient$move(PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands, float delta, float xRot,
			InteractionHand hand, float swing, ItemStack item, float lowered, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		Hand.move(pose, didiclient$right(player, hand), item);
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
	private void didiclient$turn(PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands, float delta, float xRot,
			InteractionHand hand, float swing, ItemStack item, float lowered, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		Hand.turn(pose, hand, didiclient$right(player, hand), item);
	}

	/** The game forgets its swing before a longer one of ours is done. */
	@ModifyExpressionValue(method = "submitArmWithItem", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;currentSwing:Lnet/minecraft/world/entity/LivingEntity$SwingDescription;"))
	private LivingEntity.SwingDescription didiclient$keepSwinging(LivingEntity.SwingDescription swing) {
		return Hand.current(swing);
	}

	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
	private void didiclient$swingItem(float swing, PoseStack pose, int side, HumanoidArm arm, CallbackInfo ci) {
		if (Hand.swingItem(pose, swing, side)) ci.cancel();
	}

	@Unique
	private static boolean didiclient$right(PlayerRenderState player, InteractionHand hand) {
		if (player.avatarRenderState == null) return true;
		return player.avatarRenderState.mainArm == HumanoidArm.RIGHT == (hand == InteractionHand.MAIN_HAND);
	}
}
