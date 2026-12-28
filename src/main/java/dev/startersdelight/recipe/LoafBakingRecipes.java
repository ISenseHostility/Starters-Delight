package dev.startersdelight.recipe;

import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.Level;

/**
 * Baking for furnaces, smokers and campfires (which also covers the Farmer's Delight stove). Only risen loaves bake,
 * and the result keeps the starter data and the carved pattern.
 */
public final class LoafBakingRecipes {
    private LoafBakingRecipes() {}

    private static boolean isRisen(SingleRecipeInput input) {
        return input.item().has(ModDataComponents.RISEN);
    }

    private static ItemStack keepLoafData(ItemStack result, SingleRecipeInput input) {
        result.copyFrom(input.item(), ModDataComponents.LOAF.get());
        return result;
    }

    public static class Smelting extends SmeltingRecipe {
        public Smelting(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
            super(group, category, ingredient, result, experience, time);
        }

        @Override
        public boolean matches(SingleRecipeInput input, Level level) {
            return isRisen(input) && super.matches(input, level);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
            return keepLoafData(super.assemble(input, registries), input);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.LOAF_SMELTING.get();
        }
    }

    public static class Smoking extends SmokingRecipe {
        public Smoking(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
            super(group, category, ingredient, result, experience, time);
        }

        @Override
        public boolean matches(SingleRecipeInput input, Level level) {
            return isRisen(input) && super.matches(input, level);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
            return keepLoafData(super.assemble(input, registries), input);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.LOAF_SMOKING.get();
        }
    }

    public static class Campfire extends CampfireCookingRecipe {
        public Campfire(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
            super(group, category, ingredient, result, experience, time);
        }

        @Override
        public boolean matches(SingleRecipeInput input, Level level) {
            return isRisen(input) && super.matches(input, level);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
            return keepLoafData(super.assemble(input, registries), input);
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.LOAF_CAMPFIRE.get();
        }
    }
}
