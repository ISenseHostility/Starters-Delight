package dev.startersdelight.entity;

import dev.startersdelight.StartersDelight;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;

/** Hops to flour, dough and bread on the ground and eats it. Respects the mobGriefing game rule. */
class EatDroppedFoodGoal extends Goal {
    private static final double SEARCH_RANGE = 8.0;
    private static final double SPEED = 1.1;
    private static final double REACH = 0.7;

    private final DoughBlob blob;
    @Nullable
    private ItemEntity food;

    EatDroppedFoodGoal(DoughBlob blob) {
        this.blob = blob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!blob.wantsFood() || blob.getRandom().nextInt(reducedTickDelay(10)) != 0) return false;
        if (!(blob.level() instanceof ServerLevel level) || !StartersDelight.platform().mayGrief(level, blob)) return false;
        food = level.getEntitiesOfClass(ItemEntity.class, blob.getBoundingBox().inflate(SEARCH_RANGE, 2.0, SEARCH_RANGE), this::isEdible)
                .stream().min(Comparator.comparingDouble(blob::distanceToSqr)).orElse(null);
        return food != null && blob.getNavigation().moveTo(food, SPEED);
    }

    private boolean isEdible(ItemEntity item) {
        return item.isAlive() && !item.hasPickUpDelay() && DoughBlob.isFood(item.getItem());
    }

    @Override
    public boolean canContinueToUse() {
        return food != null && isEdible(food) && blob.wantsFood() && !blob.getNavigation().isDone();
    }

    @Override
    public void tick() {
        // Goals can tick again before canContinueToUse is asked, and somebody else may have taken the item by then.
        if (food == null || !isEdible(food)) return;
        blob.getLookControl().setLookAt(food);
        if (!blob.getBoundingBox().inflate(REACH).intersects(food.getBoundingBox())) return;
        blob.eat(food.getItem());
        food.getItem().shrink(1);
        if (food.getItem().isEmpty()) food.discard();
        else food.setItem(food.getItem().copy());
        // One bite at a time.
        food = null;
        blob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        food = null;
        blob.getNavigation().stop();
    }
}
