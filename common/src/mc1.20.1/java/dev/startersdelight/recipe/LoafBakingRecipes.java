package dev.startersdelight.recipe;

import dev.startersdelight.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** {@link LoafBaking} for the three blocks that cook. */
public final class LoafBakingRecipes {
    private LoafBakingRecipes() {}

    /** Furnaces of this version stack everything that is the same item, so loaves of different starters have to wait. */
    private static boolean fitsIntoFurnace(Container input, ItemStack baked) {
        if (!(input instanceof AbstractFurnaceBlockEntity)) return true;
        ItemStack finished = input.getItem(2);
        return finished.isEmpty() || ItemStack.isSameItemSameTags(finished, LoafBaking.keepLoafData(baked, input.getItem(0)));
    }

    public static class Smelting extends SmeltingRecipe implements LoafBaking {
        public Smelting(SmeltingRecipe base) {
            super(base.getId(), base.getGroup(), base.category(), base.getIngredients().get(0), base.getResultItem(RegistryAccess.EMPTY),
                    base.getExperience(), base.getCookingTime());
        }

        @Override
        public boolean matches(Container input, Level level) {
            return LoafBaking.isReady(input.getItem(0)) && super.matches(input, level) && fitsIntoFurnace(input, getResultItem(RegistryAccess.EMPTY));
        }

        @Override
        public ItemStack assemble(Container input, RegistryAccess registries) {
            return LoafBaking.keepLoafData(super.assemble(input, registries), input.getItem(0));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.LOAF_SMELTING.get();
        }
    }

    public static class Smoking extends SmokingRecipe implements LoafBaking {
        public Smoking(SmokingRecipe base) {
            super(base.getId(), base.getGroup(), base.category(), base.getIngredients().get(0), base.getResultItem(RegistryAccess.EMPTY),
                    base.getExperience(), base.getCookingTime());
        }

        @Override
        public boolean matches(Container input, Level level) {
            return LoafBaking.isReady(input.getItem(0)) && super.matches(input, level) && fitsIntoFurnace(input, getResultItem(RegistryAccess.EMPTY));
        }

        @Override
        public ItemStack assemble(Container input, RegistryAccess registries) {
            return LoafBaking.keepLoafData(super.assemble(input, registries), input.getItem(0));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.LOAF_SMOKING.get();
        }
    }

    public static class Campfire extends CampfireCookingRecipe implements LoafBaking {
        public Campfire(CampfireCookingRecipe base) {
            super(base.getId(), base.getGroup(), base.category(), base.getIngredients().get(0), base.getResultItem(RegistryAccess.EMPTY),
                    base.getExperience(), base.getCookingTime());
        }

        @Override
        public boolean matches(Container input, Level level) {
            return LoafBaking.isReady(input.getItem(0)) && super.matches(input, level) && fitsIntoFurnace(input, getResultItem(RegistryAccess.EMPTY));
        }

        @Override
        public ItemStack assemble(Container input, RegistryAccess registries) {
            return LoafBaking.keepLoafData(super.assemble(input, registries), input.getItem(0));
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return ModRecipes.LOAF_CAMPFIRE.get();
        }
    }
}
