package dev.startersdelight.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;

public final class ModLootFunctions {
    public static final RegistryEntry<LootItemFunctionType<CopyBlockData>> COPY_BLOCK_DATA =
            RegistryEntry.of(Registries.LOOT_FUNCTION_TYPE, "copy_block_data", () -> new LootItemFunctionType<>(CopyBlockData.CODEC));

    private ModLootFunctions() {}

    public static void init() {}
}
