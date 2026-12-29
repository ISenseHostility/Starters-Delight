package dev.startersdelight.forge;

import dev.startersdelight.platform.Platform;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Things that Forge does differently depending on the Minecraft version. */
final class ForgeVersion {
    private ForgeVersion() {}

    static <T extends BlockEntity> BlockEntityType<T> blockEntityType(Platform.BlockEntityFactory<T> factory, Block... blocks) {
        return new BlockEntityType<>(factory::create, Set.of(blocks));
    }
}
