package dev.startersdelight.registry;

import com.mojang.serialization.MapCodec;
import dev.startersdelight.recipe.CookingCodec;
import dev.startersdelight.recipe.LevainRecipe;
import dev.startersdelight.recipe.LoafBakingRecipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;

public final class ModRecipes {
    public static final RegistryEntry<RecipeSerializer<LevainRecipe>> LEVAIN =
            RegistryEntry.of(Registries.RECIPE_SERIALIZER, "levain", () -> LevainRecipe.SERIALIZER);
    public static final RegistryEntry<RecipeSerializer<SmeltingRecipe>> LOAF_SMELTING =
            cooking("loaf_smelting", LoafBakingRecipes.Smelting::new, 200);
    public static final RegistryEntry<RecipeSerializer<SmokingRecipe>> LOAF_SMOKING =
            cooking("loaf_smoking", LoafBakingRecipes.Smoking::new, 100);
    public static final RegistryEntry<RecipeSerializer<CampfireCookingRecipe>> LOAF_CAMPFIRE =
            cooking("loaf_campfire", LoafBakingRecipes.Campfire::new, 600);

    private ModRecipes() {}

    private static <T extends AbstractCookingRecipe> RegistryEntry<RecipeSerializer<T>> cooking(String name, AbstractCookingRecipe.Factory<T> factory, int time) {
        MapCodec<T> codec = CookingCodec.of(factory, time);
        return RegistryEntry.of(Registries.RECIPE_SERIALIZER, name, () -> new RecipeSerializer<>(codec, AbstractCookingRecipe.cookingStreamCodec(factory)));
    }

    public static void init() {}
}
