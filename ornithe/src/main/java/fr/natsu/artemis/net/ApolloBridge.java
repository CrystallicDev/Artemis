package fr.natsu.artemis.net;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.google.protobuf.Any;

import fr.natsu.artemis.ArtemisOrnithe;
import fr.natsu.artemis.module.lightning.ArtemisLightning;
import io.netty.buffer.Unpooled;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.packet.c2s.play.CustomPayloadC2SPacket;

/**
 * Client side of the Apollo plugin channel on Ornithe, mirroring the Forge ApolloNetwork: the
 * server talks protobuf {@code Any}-wrapped messages on {@code lunar:apollo}, dispatched here to
 * the module handlers by message type.
 */
public final class ApolloBridge {

    private static final ApolloBridge INSTANCE = new ApolloBridge();

    private static final String REGISTER_SEPARATOR = String.valueOf((char) 0);

    private final Map<String, ApolloPacketHandler> handlers = new ConcurrentHashMap<>();
    private final Set<String> unhandled = ConcurrentHashMap.newKeySet();

    private ApolloBridge() {
    }

    public static ApolloBridge getInstance() {
        return INSTANCE;
    }

    public void register(String messageType, ApolloPacketHandler handler) {
        this.handlers.put(messageType, handler);
    }

    /** Announces the Apollo channel after login, so the server starts sending module messages. */
    public void announceChannels(ClientPlayNetworkHandler handler) {
        PacketByteBuf buffer = new PacketByteBuf(Unpooled.buffer());
        String channels = String.join(REGISTER_SEPARATOR, ApolloProtocol.CHANNEL, ArtemisLightning.CHANNEL);
        buffer.writeBytes(channels.getBytes(StandardCharsets.UTF_8));
        handler.sendPacket(new CustomPayloadC2SPacket(ApolloProtocol.REGISTER_CHANNEL, buffer));
        ArtemisOrnithe.LOGGER.info("[Apollo] channel announced to the server");
        this.unhandled.clear();
    }

    public void handleIncoming(byte[] payload) {
        Any any;
        try {
            any = Any.parseFrom(payload);
        } catch (Exception e) {
            ArtemisOrnithe.LOGGER.warn("[Apollo] unreadable payload ({} bytes): {}", payload.length, e.toString());
            return;
        }

        String type = ApolloProtocol.messageType(any.getTypeUrl());
        ApolloPacketHandler handler = this.handlers.get(type);
        if (handler == null) {
            if (this.unhandled.add(type)) {
                ArtemisOrnithe.LOGGER.info("[Apollo] message without a ported module yet: {}", type);
            }
            return;
        }

        try {
            handler.handle(any);
        } catch (Exception e) {
            ArtemisOrnithe.LOGGER.error("[Apollo] error in the handler for {}", type, e);
        }
    }
}
