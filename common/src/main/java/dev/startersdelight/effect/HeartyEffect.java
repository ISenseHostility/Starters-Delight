package dev.startersdelight.effect;

import dev.startersdelight.compat.CompatEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/** Slowly refills saturation. Stands in for Nourishment in games without Farmer's Delight. */
public class HeartyEffect extends CompatEffect {
    private static final int INTERVAL = 80;

    public HeartyEffect() {
        super(0xE8B45A);
    }

    @Override
    protected void everyTick(LivingEntity entity) {
        if (entity.tickCount % INTERVAL != 0 || entity.level().isClientSide() || !(entity instanceof Player player)) return;
        FoodData food = player.getFoodData();
        if (food.getSaturationLevel() < food.getFoodLevel()) {
            food.setSaturation(Math.min(food.getFoodLevel(), food.getSaturationLevel() + 1.0F));
        }
    }
}
