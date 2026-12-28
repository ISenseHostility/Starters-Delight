package dev.startersdelight;

import dev.startersdelight.network.ScoreLoafPayload;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModCreativeTab;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModLootFunctions;
import dev.startersdelight.registry.ModMobEffects;
import dev.startersdelight.registry.ModRecipes;
import dev.startersdelight.registry.ModTriggers;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(StartersDelight.MOD_ID)
public class StartersDelight {
    public static final String MOD_ID = "startersdelight";

    public StartersDelight(IEventBus modBus, ModContainer container) {
        ModDataComponents.REGISTER.register(modBus);
        ModBlocks.REGISTER.register(modBus);
        ModItems.REGISTER.register(modBus);
        ModBlockEntities.REGISTER.register(modBus);
        ModMobEffects.REGISTER.register(modBus);
        ModRecipes.REGISTER.register(modBus);
        ModLootFunctions.REGISTER.register(modBus);
        ModEntities.REGISTER.register(modBus);
        ModTriggers.REGISTER.register(modBus);
        ModCreativeTab.REGISTER.register(modBus);

        modBus.addListener(ScoreLoafPayload::register);
        modBus.addListener(ModEntities::registerAttributes);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
