package dev.startersdelight.recipe;

import dev.startersdelight.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** A shapeless recipe whose result remembers which starter went into it. */
public class LevainRecipe extends ShapelessRecipe {
    public LevainRecipe(ShapelessRecipe base) {
        super(base.getId(), base.getGroup(), base.category(), base.getResultItem(RegistryAccess.EMPTY), base.getIngredients());
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registries) {
        return Levain.mix(super.assemble(container, registries), container.getItems());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.LEVAIN.get();
    }
}
