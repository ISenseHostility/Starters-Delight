package dev.startersdelight;

import dev.startersdelight.platform.Platform;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModCreativeTab;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModLootFunctions;
import dev.startersdelight.registry.ModMobEffects;
import dev.startersdelight.registry.ModRecipes;
import dev.startersdelight.registry.ModTriggers;

public final class StartersDelight {
    public static final String MOD_ID = "startersdelight";

    private static Platform platform;

    private StartersDelight() {}

    /** Called once by the entry point of each loader, before anything is registered. */
    public static void init(Platform loader) {
        platform = loader;
        Config.load(loader.configFolder());
        ModItemData.init();
        ModBlocks.init();
        ModItems.init();
        ModBlockEntities.init();
        ModEntities.init();
        ModMobEffects.init();
        ModRecipes.init();
        ModLootFunctions.init();
        ModTriggers.init();
        ModCreativeTab.init();
    }

    public static Platform platform() {
        return platform;
    }
}
