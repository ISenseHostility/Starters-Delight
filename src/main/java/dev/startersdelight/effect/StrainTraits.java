package dev.startersdelight.effect;

import dev.startersdelight.culture.Genes;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Maturity;
import dev.startersdelight.culture.Strain;
import dev.startersdelight.registry.ModMobEffects;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import vectorwing.farmersdelight.common.registry.ModEffects;

/** What one slice of bread does to whoever eats it. */
public final class StrainTraits {
    private static final int NOURISHMENT_TICKS = 60 * 20;
    private static final int FROSTPROOF_TICKS = 120 * 20;
    private static final int FIRE_RESISTANCE_TICKS = 8 * 20;

    private static final float MAX_CURE_STRENGTH = 0.9F;

    private StrainTraits() {}

    public static void apply(LivingEntity eater, LoafData bread) {
        if (eater.level().isClientSide) return;
        Genes genes = bread.genes();
        apply(eater, genes.main(), bread.maturity(), genes.breadStrength());
        genes.second().ifPresent(strain -> apply(eater, strain, bread.maturity(), genes.breadStrength() * Genes.SECOND_STRENGTH));
    }

    private static void apply(LivingEntity eater, Strain strain, Maturity maturity, float strength) {
        float multiplier = maturity.durationMultiplier() * strength;
        switch (strain) {
            case MEADOW -> give(eater, ModEffects.NOURISHMENT, NOURISHMENT_TICKS * multiplier);
            case FROST -> give(eater, ModMobEffects.FROSTPROOF, FROSTPROOF_TICKS * multiplier);
            case EMBER -> give(eater, MobEffects.FIRE_RESISTANCE, FIRE_RESISTANCE_TICKS * multiplier);
            case BOG -> shortenHarmfulEffects(eater, Math.min(MAX_CURE_STRENGTH, maturity.cureStrength() * strength));
        }
    }

    private static void give(LivingEntity eater, Holder<MobEffect> effect, float ticks) {
        eater.addEffect(new MobEffectInstance(effect, Math.round(ticks)));
    }

    private static void shortenHarmfulEffects(LivingEntity eater, float strength) {
        for (MobEffectInstance active : List.copyOf(eater.getActiveEffects())) {
            if (active.getEffect().value().getCategory() != MobEffectCategory.HARMFUL || active.isInfiniteDuration()) continue;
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
