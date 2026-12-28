package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.effect.FrostproofEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> REGISTER = DeferredRegister.create(Registries.MOB_EFFECT, StartersDelight.MOD_ID);

    public static final DeferredHolder<MobEffect, FrostproofEffect> FROSTPROOF = REGISTER.register("frostproof", FrostproofEffect::new);

    private ModMobEffects() {}
}
