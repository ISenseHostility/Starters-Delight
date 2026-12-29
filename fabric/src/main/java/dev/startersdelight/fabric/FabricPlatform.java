package dev.startersdelight.fabric;

import dev.startersdelight.network.ScoreLoaf;
import dev.startersdelight.platform.Platform;
import java.nio.file.Path;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

final class FabricPlatform implements Platform {
    @Override
    public Path configFolder() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public CreativeModeTab.Builder creativeTab() {
        return FabricVersion.creativeTab();
    }

    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
        return FabricBlockEntityTypeBuilder.<T>create(factory::create, blocks).build();
    }

    @Override
    public boolean mayGrief(ServerLevel level, Entity entity) {
        return FabricVersion.mobGriefing(level);
    }

    @Override
    public void sendToServer(ScoreLoaf packet) {
        FabricClientNetwork.send(packet);
    }

    @Override
    public void syncConfig(ServerPlayer player) {
        FabricNetwork.syncConfig(player);
    }
}
