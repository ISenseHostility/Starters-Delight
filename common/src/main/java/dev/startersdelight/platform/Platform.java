package dev.startersdelight.platform;

import dev.startersdelight.network.ScoreLoaf;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The few things every mod loader does in its own way. */
public interface Platform {
    Path configFolder();

    CreativeModeTab.Builder creativeTab();

    <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks);

    /** Whether this entity may change the world. Follows the mobGriefing game rule and, where they exist, loader events. */
    boolean mayGrief(ServerLevel level, Entity entity);

    void sendToServer(ScoreLoaf packet);

    /** Tells a client which settings this server uses. */
    void syncConfig(ServerPlayer player);

    @FunctionalInterface
    interface BlockEntityFactory<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }
}
