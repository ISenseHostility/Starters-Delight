package dev.startersdelight.registry;

import dev.startersdelight.compat.Mc;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Items a starter eats. */
    public static final TagKey<Item> STARTER_FOOD = Mc.tag(Registries.ITEM, "starter_food");
    /** Items a dough blob picks up from the ground or takes from a player. */
    public static final TagKey<Item> DOUGH_BLOB_FOOD = Mc.tag(Registries.ITEM, "dough_blob_food");
    /** Knives of other mods, and shears for games without any. */
    public static final TagKey<Item> CARVING_TOOLS = Mc.tag(Registries.ITEM, "carving_tools");
    /** Blocks that make dough next to them rise faster, as long as they are lit. */
    public static final TagKey<Block> HEAT_SOURCES = Mc.tag(Registries.BLOCK, "heat_sources");
    public static final TagKey<Biome> BOG_BIOMES = Mc.tag(Registries.BIOME, "bog_biomes");

    private ModTags() {}
}
