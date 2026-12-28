package dev.startersdelight.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Thaws the wearer every tick, so powder snow can never freeze them. */
public class FrostproofEffect extends MobEffect {
    public FrostproofEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xBFE3F2);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.getTicksFrozen() > 0) entity.setTicksFrozen(0);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
