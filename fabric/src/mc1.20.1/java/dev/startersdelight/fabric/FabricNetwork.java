package dev.startersdelight.fabric;

import dev.startersdelight.Config;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.network.ScoreLoaf;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

final class FabricNetwork {
    static final ResourceLocation SCORE_LOAF = Mc.id("score_loaf");
    static final ResourceLocation CONFIG = Mc.id("config");

    private FabricNetwork() {}

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(SCORE_LOAF, (server, player, handler, buffer, sender) -> {
            ScoreLoaf packet = ScoreLoaf.read(buffer);
            server.execute(() -> packet.apply(player));
        });
    }

    static void syncConfig(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, CONFIG)) return;
        FriendlyByteBuf buffer = PacketByteBufs.create();
        Config.local().write(buffer);
        ServerPlayNetworking.send(player, CONFIG, buffer);
    }
}
