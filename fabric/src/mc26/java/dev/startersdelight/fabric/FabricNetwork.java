package dev.startersdelight.fabric;

import dev.startersdelight.Config;
import dev.startersdelight.network.ConfigPayload;
import dev.startersdelight.network.ScoreLoafPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

final class FabricNetwork {
    private FabricNetwork() {}

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(ScoreLoafPayload.TYPE, ScoreLoafPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ConfigPayload.TYPE, ConfigPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ScoreLoafPayload.TYPE, (payload, context) -> payload.packet().apply(context.player()));
    }

    static void syncConfig(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, ConfigPayload.TYPE)) ServerPlayNetworking.send(player, new ConfigPayload(Config.local()));
    }
}
