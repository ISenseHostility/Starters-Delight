package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.StarterJarBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {
    public static final RegistryEntry<BlockEntityType<StarterJarBlockEntity>> STARTER_JAR = RegistryEntry.of(Registries.BLOCK_ENTITY_TYPE,
            "starter_jar", () -> StartersDelight.platform().blockEntityType(StarterJarBlockEntity::new, ModBlocks.STARTER_JAR.get()));
    public static final RegistryEntry<BlockEntityType<LoafBlockEntity>> LOAF = RegistryEntry.of(Registries.BLOCK_ENTITY_TYPE,
            "loaf", () -> StartersDelight.platform().blockEntityType(LoafBlockEntity::new, ModBlocks.RAW_LOAF.get(), ModBlocks.SOURDOUGH_LOAF.get()));

    private ModBlockEntities() {}

    public static void init() {}
}
