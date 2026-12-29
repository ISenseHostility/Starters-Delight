package dev.startersdelight.compat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** A helpful effect that does something every tick. */
public abstract class CompatEffect extends MobEffect {
    protected CompatEffect(int color) {
        super(MobEffectCategory.BENEFICIAL, color);
    }

    protected abstract void everyTick(LivingEntity entity);

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        everyTick(entity);
        return true;
    }
}
