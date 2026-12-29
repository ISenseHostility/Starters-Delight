package dev.startersdelight.recipe;

import dev.startersdelight.registry.ModRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.Level;

/** {@link LoafBaking} for the three blocks that cook. */
public final class LoafBakingRecipes {
    private LoafBakingRecipes() {}

    public static class Smelting extends SmeltingRecipe implements LoafBaking {
        public Smelting(Recipe.CommonInfo info, CookingBookInfo book, Ingredient ingredient, ItemStackTemplate result, float experience, int time) {
            super(info, book, ingredient, result, experience, time);
        }

        @Override
        public boolean matches(SingleRecipeInput input, Level level) {
            return LoafBaking.isRisen(input.item()) && super.matches(input, level);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input) {
            return LoafBaking.keepLoafData(super.assemble(input), input.item());
        }

        @Override
        public RecipeSerializer<SmeltingRecipe> getSerializer() {
            return ModRecipes.LOAF_SMELTING.get();
        }
    }

    public static class Smoking extends SmokingRecipe implements LoafBaking {
        public Smoking(Recipe.CommonInfo info, CookingBookInfo book, Ingredient ingredient, ItemStackTemplate result, float experience, int time) {
            super(info, book, ingredient, result, experience, time);
        }

        @Override
        public boolean matches(SingleRecipeInput input, Level level) {
            return LoafBaking.isRisen(input.item()) && super.matches(input, level);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input) {
            return LoafBaking.keepLoafData(super.assemble(input), input.item());
        }

        @Override
        public RecipeSerializer<SmokingRecipe> getSerializer() {
            return ModRecipes.LOAF_SMOKING.get();
        }
    }

    public static class Campfire extends CampfireCookingRecipe implements LoafBaking {
        public Campfire(Recipe.CommonInfo info, CookingBookInfo book, Ingredient ingredient, ItemStackTemplate result, float experience, int time) {
            super(info, book, ingredient, result, experience, time);
        }

        @Override
        public boolean matches(SingleRecipeInput input, Level level) {
            return LoafBaking.isRisen(input.item()) && super.matches(input, level);
        }

        @Override
        public ItemStack assemble(SingleRecipeInput input) {
            return LoafBaking.keepLoafData(super.assemble(input), input.item());
        }

        @Override
        public RecipeSerializer<CampfireCookingRecipe> getSerializer() {
            return ModRecipes.LOAF_CAMPFIRE.get();
        }
    }
}
