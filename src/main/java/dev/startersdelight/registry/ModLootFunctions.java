package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModLootFunctions {
    public static final DeferredRegister<LootItemFunctionType<?>> REGISTER =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, StartersDelight.MOD_ID);

    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<ForgetPatternFunction>> FORGET_PATTERN =
            REGISTER.register("forget_pattern", () -> new LootItemFunctionType<>(ForgetPatternFunction.CODEC));

    private ModLootFunctions() {}
}
