package dev.startersdelight.registry;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;

public final class ModLootFunctions {
    public static final RegistryEntry<MapCodec<CopyBlockData>> COPY_BLOCK_DATA =
            RegistryEntry.of(Registries.LOOT_FUNCTION_TYPE, "copy_block_data", () -> CopyBlockData.CODEC);

    private ModLootFunctions() {}

    public static void init() {}
}
