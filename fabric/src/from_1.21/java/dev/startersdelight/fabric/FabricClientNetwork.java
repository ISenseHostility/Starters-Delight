package dev.startersdelight.fabric;

import dev.startersdelight.Config;
import dev.startersdelight.network.ConfigPayload;
import dev.startersdelight.network.ScoreLoaf;
import dev.startersdelight.network.ScoreLoafPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Only for the client. */
final class FabricClientNetwork {
    private FabricClientNetwork() {}

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ConfigPayload.TYPE, (payload, context) -> Config.use(payload.values()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> Config.use(Config.local())));
    }

    static void send(ScoreLoaf packet) {
        ClientPlayNetworking.send(new ScoreLoafPayload(packet));
    }
}
