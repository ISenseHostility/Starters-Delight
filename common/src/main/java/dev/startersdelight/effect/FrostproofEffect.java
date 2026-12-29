package dev.startersdelight.effect;

import dev.startersdelight.compat.CompatEffect;
import net.minecraft.world.entity.LivingEntity;

/** Thaws the wearer every tick, so powder snow can never freeze them. */
public class FrostproofEffect extends CompatEffect {
    public FrostproofEffect() {
        super(0xBFE3F2);
    }

    @Override
    protected void everyTick(LivingEntity entity) {
        if (entity.getTicksFrozen() > 0) entity.setTicksFrozen(0);
    }
}
