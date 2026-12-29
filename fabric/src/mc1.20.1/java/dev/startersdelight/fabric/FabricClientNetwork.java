package dev.startersdelight.fabric;

import dev.startersdelight.Config;
import dev.startersdelight.network.ScoreLoaf;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;

/** Only for the client. */
final class FabricClientNetwork {
    private FabricClientNetwork() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FabricNetwork.CONFIG, (client, handler, buffer, sender) -> {
            Config.Values values = Config.Values.read(buffer);
            client.execute(() -> Config.use(values));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> Config.use(Config.local())));
    }

    static void send(ScoreLoaf packet) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        packet.write(buffer);
        ClientPlayNetworking.send(FabricNetwork.SCORE_LOAF, buffer);
    }
}
