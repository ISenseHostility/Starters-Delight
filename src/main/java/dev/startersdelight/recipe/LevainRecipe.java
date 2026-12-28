package dev.startersdelight.recipe;

import com.mojang.serialization.MapCodec;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** A shapeless recipe whose result remembers which starter went into it. */
public class LevainRecipe extends ShapelessRecipe {
    public LevainRecipe(ShapelessRecipe base) {
        super(base.getGroup(), base.category(), base.getResultItem(RegistryAccess.EMPTY), base.getIngredients());
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack loaves = super.assemble(input, registries);
        for (ItemStack ingredient : input.items()) {
            Culture culture = ingredient.get(ModDataComponents.CULTURE);
            if (culture != null) loaves.set(ModDataComponents.LOAF, culture.toLoaf());
        }
        return loaves;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.LEVAIN.get();
    }

    public static class Serializer implements RecipeSerializer<LevainRecipe> {
        private static final MapCodec<LevainRecipe> CODEC = RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(LevainRecipe::new, r -> r);
        private static final StreamCodec<RegistryFriendlyByteBuf, LevainRecipe> STREAM_CODEC =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(LevainRecipe::new, r -> r);

        @Override
        public MapCodec<LevainRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LevainRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
