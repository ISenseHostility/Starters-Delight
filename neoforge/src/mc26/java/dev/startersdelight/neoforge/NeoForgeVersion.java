package dev.startersdelight.neoforge;

import dev.startersdelight.platform.Platform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Things that NeoForge does differently depending on the Minecraft version. */
final class NeoForgeVersion {
    private NeoForgeVersion() {}

    static <T extends BlockEntity> BlockEntityType<T> blockEntityType(Platform.BlockEntityFactory<T> factory, Block... blocks) {
        return new BlockEntityType<>(factory::create, blocks);
    }

    /** Only called by the client. */
    static void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }
}
