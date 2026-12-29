package dev.startersdelight.registry;

import dev.startersdelight.effect.FrostproofEffect;
import dev.startersdelight.effect.HeartyEffect;
import net.minecraft.core.registries.Registries;

public final class ModMobEffects {
    public static final RegistryEntry<FrostproofEffect> FROSTPROOF = RegistryEntry.of(Registries.MOB_EFFECT, "frostproof", FrostproofEffect::new);
    public static final RegistryEntry<HeartyEffect> HEARTY = RegistryEntry.of(Registries.MOB_EFFECT, "hearty", HeartyEffect::new);

    private ModMobEffects() {}

    public static void init() {}
}
