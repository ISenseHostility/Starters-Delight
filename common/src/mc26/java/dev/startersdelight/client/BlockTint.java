package dev.startersdelight.client;

import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Blocks list one of these per tint index since Minecraft 26. */
@FunctionalInterface
public interface BlockTint extends BlockTintSource {
    int at(BlockAndTintGetter level, BlockPos pos);

    @Override
    default int color(BlockState state) {
        return at(null, null);
    }

    @Override
    default int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return at(level, pos);
    }
}
