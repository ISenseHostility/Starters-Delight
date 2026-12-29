package dev.startersdelight.recipe;

import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModItemData;
import net.minecraft.world.item.ItemStack;

/**
 * Baking for furnaces, smokers and campfires, which also covers the stove of Farmer's Delight. Only risen loaves bake,
 * and the result keeps the starter and the carved pattern.
 */
public interface LoafBaking {
    static boolean isRisen(ItemStack loaf) {
        return ModItemData.RISEN.has(loaf);
    }

    static ItemStack keepLoafData(ItemStack baked, ItemStack loaf) {
        LoafData data = ModItemData.LOAF.get(loaf);
        if (data == null) return baked;
        ItemStack result = baked.copy();
        ModItemData.LOAF.set(result, data);
        return result;
    }
}
