package dev.startersdelight.recipe;

import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import net.minecraft.world.item.ItemStack;

/**
 * Baking for furnaces, smokers and campfires, which also covers the stove of Farmer's Delight. Loaves only bake once they
 * have risen, a scoop of starter turns into pancakes right away. The result keeps the starter and the carved pattern.
 */
public interface LoafBaking {
    static boolean isReady(ItemStack dough) {
        return !dough.is(ModItems.RAW_LOAF.get()) || ModItemData.RISEN.has(dough);
    }

    static ItemStack keepLoafData(ItemStack baked, ItemStack dough) {
        Culture scoop = ModItemData.CULTURE.get(dough);
        LoafData data = scoop != null ? scoop.toLoaf() : ModItemData.LOAF.get(dough);
        if (data == null) return baked;
        ItemStack result = baked.copy();
        ModItemData.LOAF.set(result, data);
        return result;
    }
}
