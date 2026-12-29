package dev.startersdelight.forge;

import dev.startersdelight.Config;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.network.ScoreLoaf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

final class ForgeNetwork {
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(Mc.id("main")).networkProtocolVersion(1).simpleChannel()
            .messageBuilder(ScoreLoaf.class, NetworkDirection.PLAY_TO_SERVER)
            .encoder(ScoreLoaf::write).decoder(ScoreLoaf::read)
            .consumerMainThread((packet, context) -> packet.apply(context.getSender())).add()
            .messageBuilder(Config.Values.class, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Config.Values::write).decoder(Config.Values::read)
            .consumerMainThread((values, context) -> Config.use(values)).add()
            .build();

    private ForgeNetwork() {}

    /** Creates the channel, which has to happen while the game is starting. */
    static void register() {}

    static void sendToServer(ScoreLoaf packet) {
        CHANNEL.send(packet, PacketDistributor.SERVER.noArg());
    }

    static void syncConfig(ServerPlayer player) {
        CHANNEL.send(Config.local(), PacketDistributor.PLAYER.with(player));
    }
}
