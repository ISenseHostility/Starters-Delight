package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTagKeys {
    /** Items a starter eats. */
    public static final TagKey<Item> STARTER_FOOD = TagKey.create(Registries.ITEM, StartersDelight.id("starter_food"));

    /** Items a dough blob picks up from the ground or takes from a player. */
    public static final TagKey<Item> DOUGH_BLOB_FOOD = TagKey.create(Registries.ITEM, StartersDelight.id("dough_blob_food"));

    private ModTagKeys() {}
}
