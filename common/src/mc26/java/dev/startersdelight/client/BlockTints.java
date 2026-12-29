package dev.startersdelight.client;

import dev.startersdelight.registry.ModBlocks;
import java.util.List;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.Block;

public final class BlockTints {
    private BlockTints() {}

    public static void register(Registrar registrar) {
        registrar.register(List.of((BlockTint) (level, pos) -> Tints.jarBlock(level, pos, 0), (BlockTint) (level, pos) -> Tints.jarBlock(level, pos, 1)),
                ModBlocks.STARTER_JAR.get());
        registrar.register(List.of((BlockTint) Tints::rawLoafBlock), ModBlocks.RAW_LOAF.get());
        registrar.register(List.of((BlockTint) Tints::loafBlock), ModBlocks.SOURDOUGH_LOAF.get());
    }

    public interface Registrar {
        void register(List<BlockTintSource> tints, Block... blocks);
    }
}
