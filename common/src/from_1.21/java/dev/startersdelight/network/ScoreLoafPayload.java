package dev.startersdelight.network;

import dev.startersdelight.compat.Mc;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** {@link ScoreLoaf} in the wrapping that packets need since Minecraft 1.20.5. */
public record ScoreLoafPayload(ScoreLoaf packet) implements CustomPacketPayload {
    public static final Type<ScoreLoafPayload> TYPE = new Type<>(Mc.id("score_loaf"));
    public static final StreamCodec<FriendlyByteBuf, ScoreLoafPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> payload.packet.write(buffer), buffer -> new ScoreLoafPayload(ScoreLoaf.read(buffer)));

    @Override
    public Type<ScoreLoafPayload> type() {
        return TYPE;
    }
}
