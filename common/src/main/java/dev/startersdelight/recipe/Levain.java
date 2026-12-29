package dev.startersdelight.recipe;

import dev.startersdelight.culture.Culture;
import dev.startersdelight.registry.ModItemData;
import net.minecraft.world.item.ItemStack;

/** Dough remembers which starter went into it. */
final class Levain {
    private Levain() {}

    static ItemStack mix(ItemStack dough, Iterable<ItemStack> ingredients) {
        for (ItemStack ingredient : ingredients) {
            Culture culture = ModItemData.CULTURE.get(ingredient);
            if (culture != null) ModItemData.LOAF.set(dough, culture.toLoaf());
        }
        return dough;
    }
}
