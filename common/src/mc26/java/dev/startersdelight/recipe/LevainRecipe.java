package dev.startersdelight.recipe;

import dev.startersdelight.registry.ModRecipes;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/** A shapeless recipe whose result remembers which starter went into it. */
public record LevainRecipe(ShapelessRecipe base) implements CraftingRecipe {
    public static final RecipeSerializer<LevainRecipe> SERIALIZER = new RecipeSerializer<>(
            ShapelessRecipe.MAP_CODEC.xmap(LevainRecipe::new, LevainRecipe::base),
            ShapelessRecipe.STREAM_CODEC.map(LevainRecipe::new, LevainRecipe::base));

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return base.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return Levain.mix(base.assemble(input), input.items());
    }

    @Override
    public RecipeSerializer<LevainRecipe> getSerializer() {
        return ModRecipes.LEVAIN.get();
    }

    @Override
    public CraftingBookCategory category() {
        return base.category();
    }

    @Override
    public String group() {
        return base.group();
    }

    @Override
    public boolean showNotification() {
        return base.showNotification();
    }

    @Override
    public PlacementInfo placementInfo() {
        return base.placementInfo();
    }

    @Override
    public List<RecipeDisplay> display() {
        return base.display();
    }
}
