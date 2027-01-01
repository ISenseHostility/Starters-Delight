package dev.startersdelight.registry;

import dev.startersdelight.compat.Dispensing;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.item.LoafItem;
import dev.startersdelight.item.LoafSliceItem;
import dev.startersdelight.item.PancakesItem;
import dev.startersdelight.item.StarterBowlItem;
import dev.startersdelight.item.StarterJarItem;
import dev.startersdelight.item.StencilItem;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ModItems {
    public static final int SLICE_NUTRITION = 3;
    public static final float SLICE_SATURATION = 0.6F;
    private static final int PANCAKES_NUTRITION = 5;
    private static final float PANCAKES_SATURATION = 0.5F;

    public static final RegistryEntry<Item> FLOUR = item("flour", Dispensing.flour());
    public static final RegistryEntry<StarterJarItem> STARTER_JAR = item("starter_jar",
            () -> new StarterJarItem(ModBlocks.STARTER_JAR.get(), Mc.blockItemProperties("starter_jar").stacksTo(16)));
    public static final RegistryEntry<StarterBowlItem> STARTER_BOWL = item("starter_bowl",
            () -> new StarterBowlItem(Mc.itemProperties("starter_bowl").stacksTo(16).craftRemainder(Items.BOWL)));
    public static final RegistryEntry<LoafItem> RAW_LOAF = item("raw_sourdough_loaf",
            () -> new LoafItem(ModBlocks.RAW_LOAF.get(), Mc.blockItemProperties("raw_sourdough_loaf")));
    public static final RegistryEntry<LoafItem> SOURDOUGH_LOAF = item("sourdough_loaf",
            () -> new LoafItem(ModBlocks.SOURDOUGH_LOAF.get(), Mc.blockItemProperties("sourdough_loaf")));
    public static final RegistryEntry<LoafSliceItem> SOURDOUGH_SLICE = item("sourdough_slice",
            () -> new LoafSliceItem(Mc.itemProperties("sourdough_slice").food(Mc.food(SLICE_NUTRITION, SLICE_SATURATION))));
    public static final RegistryEntry<StencilItem> SCORING_STENCIL = item("scoring_stencil",
            () -> new StencilItem(Mc.itemProperties("scoring_stencil").stacksTo(1)));
    public static final RegistryEntry<Item> DOUGH_BLOB_SPAWN_EGG = item("dough_blob_spawn_egg",
            () -> Mc.spawnEgg(ModEntities.DOUGH_BLOB.get(), 0xF4EAD2, 0xD9A24A, Mc.itemProperties("dough_blob_spawn_egg")));
    // New items go last, or Forge 1.20.1 warns about changed numbers in older worlds.
    public static final RegistryEntry<PancakesItem> SOURDOUGH_PANCAKES = item("sourdough_pancakes",
            () -> new PancakesItem(Mc.itemProperties("sourdough_pancakes").stacksTo(16).food(Mc.food(PANCAKES_NUTRITION, PANCAKES_SATURATION))));

    private ModItems() {}

    private static <T extends Item> RegistryEntry<T> item(String name, Supplier<T> factory) {
        return RegistryEntry.of(Registries.ITEM, name, factory);
    }

    public static void init() {}
}
