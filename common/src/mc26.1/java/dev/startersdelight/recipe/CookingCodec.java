package dev.startersdelight.recipe;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;

public final class CookingCodec {
    private CookingCodec() {}

    /** Recipes always have to name their cooking time since Minecraft 26.2, so the default only counts before that. */
    public static <T extends AbstractCookingRecipe> MapCodec<T> of(AbstractCookingRecipe.Factory<T> factory, int defaultTime) {
        return AbstractCookingRecipe.cookingMapCodec(factory, defaultTime);
    }
}
