package dev.startersdelight.forge;

import dev.startersdelight.Config;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.network.ScoreLoaf;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class ForgeNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Mc.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private ForgeNetwork() {}

    static void register() {
        CHANNEL.registerMessage(0, ScoreLoaf.class, ScoreLoaf::write, ScoreLoaf::read, (packet, context) -> {
            context.get().enqueueWork(() -> packet.apply(context.get().getSender()));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Config.Values.class, Config.Values::write, Config.Values::read, (values, context) -> {
            context.get().enqueueWork(() -> Config.use(values));
            context.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void sendToServer(ScoreLoaf packet) {
        CHANNEL.sendToServer(packet);
    }

    static void syncConfig(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), Config.local());
    }
}
