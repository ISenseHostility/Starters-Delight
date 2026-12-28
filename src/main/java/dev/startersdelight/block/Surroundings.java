package dev.startersdelight.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import vectorwing.farmersdelight.common.tag.ModTags;

/** Reads warmth and cold from the six blocks around a position. */
final class Surroundings {
    private static final float WARM_SPEED = 2.0F;
    private static final float COLD_SPEED = 0.5F;

    private Surroundings() {}

    /** Ice puts starters to sleep. */
    static boolean isIced(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockState state = level.getBlockState(pos.relative(direction));
            if (state.is(BlockTags.ICE) || state.is(Blocks.SNOW_BLOCK)) return true;
        }
        return false;
    }

    static float riseSpeed(Level level, BlockPos pos) {
        if (isWarm(level, pos)) return WARM_SPEED;
        boolean cold = isIced(level, pos) || level.getBiome(pos).value().coldEnoughToSnow(pos);
        return cold ? COLD_SPEED : 1.0F;
    }

    private static boolean isWarm(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockState state = level.getBlockState(pos.relative(direction));
            if (state.is(ModTags.Blocks.HEAT_SOURCES) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true)) return true;
        }
        return false;
    }
}
