package dev.startersdelight.neoforge;

import dev.startersdelight.Config;
import dev.startersdelight.network.ConfigPayload;
import dev.startersdelight.network.ScoreLoaf;
import dev.startersdelight.network.ScoreLoafPayload;
import dev.startersdelight.platform.Platform;
import java.nio.file.Path;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;

final class NeoForgePlatform implements Platform {
    @Override
    public Path configFolder() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return CreativeModeTab.builder();
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
        return NeoForgeVersion.blockEntityType(factory, blocks);
    }

    @Override
    public boolean mayGrief(ServerLevel level, Entity entity) {
        return EventHooks.canEntityGrief(level, entity);
    }

    @Override
    public void sendToServer(ScoreLoaf packet) {
        NeoForgeVersion.sendToServer(new ScoreLoafPayload(packet));
    }

    @Override
    public void syncConfig(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ConfigPayload(Config.local()));
    }
}
