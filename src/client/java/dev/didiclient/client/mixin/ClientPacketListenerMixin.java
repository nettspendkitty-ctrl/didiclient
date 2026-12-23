package dev.didiclient.client.mixin;

import dev.didiclient.client.skyblock.Chests;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notices treasure chests and the sparks on their locks. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
	@Inject(method = "handleBlockUpdate", at = @At("HEAD"))
	private void didiclient$block(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
		// This is called on the network thread first, and then again on ours.
		if (Minecraft.getInstance().isSameThread()) Chests.block(packet.getPos(), packet.getBlockState());
	}

	@Inject(method = "handleParticleEvent", at = @At("HEAD"))
	private void didiclient$particle(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
		if (Minecraft.getInstance().isSameThread()) Chests.particle(packet);
	}
}
