package dev.startersdelight.registry;

import dev.startersdelight.recipe.ExtendingSerializer;
import dev.startersdelight.recipe.LevainRecipe;
import dev.startersdelight.recipe.LoafBakingRecipes;
import java.util.function.Function;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipes {
    public static final RegistryEntry<RecipeSerializer<LevainRecipe>> LEVAIN =
            extending("levain", RecipeSerializer.SHAPELESS_RECIPE, LevainRecipe::new);
    public static final RegistryEntry<RecipeSerializer<LoafBakingRecipes.Smelting>> LOAF_SMELTING =
            extending("loaf_smelting", RecipeSerializer.SMELTING_RECIPE, LoafBakingRecipes.Smelting::new);
    public static final RegistryEntry<RecipeSerializer<LoafBakingRecipes.Smoking>> LOAF_SMOKING =
            extending("loaf_smoking", RecipeSerializer.SMOKING_RECIPE, LoafBakingRecipes.Smoking::new);
    public static final RegistryEntry<RecipeSerializer<LoafBakingRecipes.Campfire>> LOAF_CAMPFIRE =
            extending("loaf_campfire", RecipeSerializer.CAMPFIRE_COOKING_RECIPE, LoafBakingRecipes.Campfire::new);

    private ModRecipes() {}

    private static <B extends Recipe<?>, T extends B> RegistryEntry<RecipeSerializer<T>> extending(String name, RecipeSerializer<B> base, Function<B, T> extend) {
        return RegistryEntry.of(Registries.RECIPE_SERIALIZER, name, () -> new ExtendingSerializer<>(base, extend));
    }

    public static void init() {}
}
