package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.item.LoafItem;
import dev.startersdelight.item.LoafSliceItem;
import dev.startersdelight.item.StarterBowlItem;
import dev.startersdelight.item.StarterJarItem;
import dev.startersdelight.item.StencilItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(StartersDelight.MOD_ID);

    public static final FoodProperties SLICE_FOOD = new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build();

    public static final DeferredItem<Item> FLOUR = REGISTER.registerSimpleItem("flour");
    public static final DeferredItem<StarterJarItem> STARTER_JAR = REGISTER.registerItem("starter_jar",
            p -> new StarterJarItem(ModBlocks.STARTER_JAR.get(), p), new Item.Properties().stacksTo(16));
    public static final DeferredItem<StarterBowlItem> STARTER_BOWL = REGISTER.registerItem("starter_bowl",
            StarterBowlItem::new, new Item.Properties().stacksTo(16).craftRemainder(Items.BOWL));
    public static final DeferredItem<LoafItem> RAW_LOAF = REGISTER.registerItem("raw_sourdough_loaf",
            p -> new LoafItem(ModBlocks.RAW_LOAF.get(), p));
    public static final DeferredItem<LoafItem> SOURDOUGH_LOAF = REGISTER.registerItem("sourdough_loaf",
            p -> new LoafItem(ModBlocks.SOURDOUGH_LOAF.get(), p));
    public static final DeferredItem<LoafSliceItem> SOURDOUGH_SLICE = REGISTER.registerItem("sourdough_slice",
            LoafSliceItem::new, new Item.Properties().food(SLICE_FOOD));
    public static final DeferredItem<StencilItem> SCORING_STENCIL = REGISTER.registerItem("scoring_stencil",
            StencilItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<DeferredSpawnEggItem> DOUGH_BLOB_SPAWN_EGG = REGISTER.registerItem("dough_blob_spawn_egg",
            p -> new DeferredSpawnEggItem(ModEntities.DOUGH_BLOB, 0xF4EAD2, 0xD9A24A, p));

    private ModItems() {}
}
