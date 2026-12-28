package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTagKeys {
    /** Items a starter eats. */
    public static final TagKey<Item> STARTER_FOOD = TagKey.create(Registries.ITEM, StartersDelight.id("starter_food"));

    private ModTagKeys() {}
}
