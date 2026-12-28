package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.StarterJarBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTER =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, StartersDelight.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StarterJarBlockEntity>> STARTER_JAR = REGISTER.register(
            "starter_jar", () -> BlockEntityType.Builder.of(StarterJarBlockEntity::new, ModBlocks.STARTER_JAR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LoafBlockEntity>> LOAF = REGISTER.register(
            "loaf", () -> BlockEntityType.Builder.of(LoafBlockEntity::new, ModBlocks.RAW_LOAF.get(), ModBlocks.SOURDOUGH_LOAF.get()).build(null));

    private ModBlockEntities() {}
}
