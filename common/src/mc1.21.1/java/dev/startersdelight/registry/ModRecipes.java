package dev.startersdelight.registry;

import dev.startersdelight.recipe.LevainRecipe;
import dev.startersdelight.recipe.LoafBakingRecipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;

public final class ModRecipes {
    public static final RegistryEntry<RecipeSerializer<LevainRecipe>> LEVAIN =
            RegistryEntry.of(Registries.RECIPE_SERIALIZER, "levain", LevainRecipe.Serializer::new);
    public static final RegistryEntry<RecipeSerializer<LoafBakingRecipes.Smelting>> LOAF_SMELTING =
            cooking("loaf_smelting", LoafBakingRecipes.Smelting::new, 200);
    public static final RegistryEntry<RecipeSerializer<LoafBakingRecipes.Smoking>> LOAF_SMOKING =
            cooking("loaf_smoking", LoafBakingRecipes.Smoking::new, 100);
    public static final RegistryEntry<RecipeSerializer<LoafBakingRecipes.Campfire>> LOAF_CAMPFIRE =
            cooking("loaf_campfire", LoafBakingRecipes.Campfire::new, 600);

    private ModRecipes() {}

    private static <T extends AbstractCookingRecipe> RegistryEntry<RecipeSerializer<T>> cooking(String name, AbstractCookingRecipe.Factory<T> factory, int time) {
        return RegistryEntry.of(Registries.RECIPE_SERIALIZER, name, () -> new SimpleCookingSerializer<>(factory, time));
    }

    public static void init() {}
}
