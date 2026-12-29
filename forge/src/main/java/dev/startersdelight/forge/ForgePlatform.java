package dev.startersdelight.forge;

import dev.startersdelight.network.ScoreLoaf;
import dev.startersdelight.platform.Platform;
import java.nio.file.Path;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.loading.FMLPaths;

final class ForgePlatform implements Platform {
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
        return ForgeVersion.blockEntityType(factory, blocks);
    }

    @Override
    public boolean mayGrief(ServerLevel level, Entity entity) {
        return ForgeEventFactory.getMobGriefingEvent(level, entity);
    }

    @Override
    public void sendToServer(ScoreLoaf packet) {
        ForgeNetwork.sendToServer(packet);
    }

    @Override
    public void syncConfig(ServerPlayer player) {
        ForgeNetwork.syncConfig(player);
    }
}
