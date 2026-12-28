package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.recipe.LevainRecipe;
import dev.startersdelight.recipe.LoafBakingRecipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTER =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, StartersDelight.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, LevainRecipe.Serializer> LEVAIN =
            REGISTER.register("levain", LevainRecipe.Serializer::new);
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCookingSerializer<LoafBakingRecipes.Smelting>> LOAF_SMELTING =
            REGISTER.register("loaf_smelting", () -> new SimpleCookingSerializer<>(LoafBakingRecipes.Smelting::new, 200));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCookingSerializer<LoafBakingRecipes.Smoking>> LOAF_SMOKING =
            REGISTER.register("loaf_smoking", () -> new SimpleCookingSerializer<>(LoafBakingRecipes.Smoking::new, 100));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCookingSerializer<LoafBakingRecipes.Campfire>> LOAF_CAMPFIRE =
            REGISTER.register("loaf_campfire", () -> new SimpleCookingSerializer<>(LoafBakingRecipes.Campfire::new, 600));

    private ModRecipes() {}
}
