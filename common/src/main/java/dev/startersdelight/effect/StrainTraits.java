package dev.startersdelight.effect;

import dev.startersdelight.compat.Mc;
import dev.startersdelight.culture.Genes;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Maturity;
import dev.startersdelight.culture.Strain;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

/** What one slice of bread does to whoever eats it. */
public final class StrainTraits {
    private static final int NOURISHMENT_TICKS = 60 * 20;
    private static final int FROSTPROOF_TICKS = 120 * 20;
    private static final int FIRE_RESISTANCE_TICKS = 8 * 20;
    private static final float MAX_CURE_STRENGTH = 0.9F;

    private StrainTraits() {}

    public static void apply(LivingEntity eater, LoafData bread) {
        apply(eater, bread, 1.0F);
    }

    /** @param share how much of the effect of a slice of bread */
    public static void apply(LivingEntity eater, LoafData bread, float share) {
        if (eater.level().isClientSide()) return;
        Genes genes = bread.genes();
        apply(eater, genes.main(), bread.maturity(), share * genes.breadStrength());
        genes.second().ifPresent(strain -> apply(eater, strain, bread.maturity(), share * genes.breadStrength() * Genes.SECOND_STRENGTH));
    }

    private static void apply(LivingEntity eater, Strain strain, Maturity maturity, float strength) {
        float multiplier = maturity.durationMultiplier() * strength;
        switch (strain) {
            case MEADOW -> {
                int ticks = Math.round(NOURISHMENT_TICKS * multiplier);
                if (!Mc.giveEffect(eater, "farmersdelight:nourishment", ticks)) Mc.giveEffect(eater, "startersdelight:hearty", ticks);
            }
            case FROST -> Mc.giveEffect(eater, "startersdelight:frostproof", Math.round(FROSTPROOF_TICKS * multiplier));
            case EMBER -> Mc.giveEffect(eater, "minecraft:fire_resistance", Math.round(FIRE_RESISTANCE_TICKS * multiplier));
            case BOG -> shortenHarmfulEffects(eater, Math.min(MAX_CURE_STRENGTH, maturity.cureStrength() * strength));
        }
    }

    private static void shortenHarmfulEffects(LivingEntity eater, float strength) {
        for (MobEffectInstance active : List.copyOf(eater.getActiveEffects())) {
            if (!Mc.isHarmful(active) || active.isInfiniteDuration()) continue;
            int remaining = Math.round(active.getDuration() * (1.0F - strength));
            // Effects only get longer when added again, so the old one has to go first.
            eater.removeEffect(active.getEffect());
            if (remaining > 0) {
                eater.addEffect(new MobEffectInstance(active.getEffect(), remaining, active.getAmplifier(),
                        active.isAmbient(), active.isVisible(), active.showIcon()));
            }
        }
    }
}
