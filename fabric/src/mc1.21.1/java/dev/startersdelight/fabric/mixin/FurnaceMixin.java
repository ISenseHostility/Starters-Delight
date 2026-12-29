package dev.startersdelight.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.startersdelight.recipe.LoafBaking;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Furnaces ignore what went in and always hand out the same result. Forge and NeoForge changed that, Minecraft 26 too. */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceMixin {
    @WrapOperation(method = {"canBurn", "burn"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/crafting/Recipe;getResultItem(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack startersdelight$keepLoafData(Recipe<?> recipe, HolderLookup.Provider registries, Operation<ItemStack> original,
                                                          @Local(argsOnly = true) NonNullList<ItemStack> items) {
        ItemStack result = original.call(recipe, registries);
        return recipe instanceof LoafBaking ? LoafBaking.keepLoafData(result, items.get(0)) : result;
    }
}
