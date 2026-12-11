package fr.natsu.artemis.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.natsu.artemis.module.lightning.ArtemisLightning;
import fr.natsu.artemis.net.ApolloBridge;
import fr.natsu.artemis.net.ApolloProtocol;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.s2c.play.CustomPayloadS2CPacket;
import net.minecraft.network.packet.s2c.play.LoginS2CPacket;

/**
 * Both hooks sit at TAIL on purpose: these handlers start with the vanilla thread check, which
 * exits early on the netty thread, so TAIL only runs once, on the client thread.
 */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void artemis$announceChannels(LoginS2CPacket packet, CallbackInfo ci) {
        ApolloBridge.getInstance().announceChannels((ClientPlayNetworkHandler) (Object) this);
    }

    @Inject(method = "handleCustomPayload", at = @At("TAIL"))
    private void artemis$apolloPayload(CustomPayloadS2CPacket packet, CallbackInfo ci) {
        String channel = packet.getChannel();
        if (ApolloProtocol.CHANNEL.equals(channel)) {
            ApolloBridge.getInstance().handleIncoming(artemis$bytes(packet));
        } else if (ArtemisLightning.CHANNEL.equals(channel)) {
            ArtemisLightning.handleIncoming(artemis$bytes(packet));
        }
    }

    private static byte[] artemis$bytes(CustomPayloadS2CPacket packet) {
        PacketByteBuf data = packet.getData();
        byte[] bytes = new byte[data.readableBytes()];
        data.getBytes(data.readerIndex(), bytes);
        return bytes;
    }
}
