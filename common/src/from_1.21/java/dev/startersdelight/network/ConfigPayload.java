package dev.startersdelight.network;

import dev.startersdelight.Config;
import dev.startersdelight.compat.Mc;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The settings of the server, sent to every player who joins. */
public record ConfigPayload(Config.Values values) implements CustomPacketPayload {
    public static final Type<ConfigPayload> TYPE = new Type<>(Mc.id("config"));
    public static final StreamCodec<FriendlyByteBuf, ConfigPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> payload.values.write(buffer), buffer -> new ConfigPayload(Config.Values.read(buffer)));

    @Override
    public Type<ConfigPayload> type() {
        return TYPE;
    }
}
