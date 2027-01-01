package dev.startersdelight.forge;

import dev.startersdelight.Config;
import dev.startersdelight.client.ClientPatternTooltip;
import dev.startersdelight.client.ClientProxy;
import dev.startersdelight.client.DoughBlobLayer;
import dev.startersdelight.client.DoughBlobRenderer;
import dev.startersdelight.client.ItemLooks;
import dev.startersdelight.client.LoafRenderer;
import dev.startersdelight.client.ScoringScreen;
import dev.startersdelight.client.Tints;
import dev.startersdelight.item.PatternTooltip;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Only for the client. */
final class StartersDelightForgeClient {
    private StartersDelightForgeClient() {}

    static void register(IEventBus modBus) {
        ClientProxy.connect(() -> Minecraft.getInstance().level, pos -> Minecraft.getInstance().setScreen(new ScoringScreen(pos)));
        modBus.addListener(StartersDelightForgeClient::setup);
        modBus.addListener(StartersDelightForgeClient::registerRenderers);
        modBus.addListener(StartersDelightForgeClient::registerModels);
        modBus.addListener(StartersDelightForgeClient::registerTooltips);
        modBus.addListener(StartersDelightForgeClient::registerBlockColors);
        modBus.addListener(StartersDelightForgeClient::registerItemColors);
        MinecraftForge.EVENT_BUS.addListener(StartersDelightForgeClient::leaveServer);
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemLooks.register(ItemProperties::register));
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.LOAF.get(), LoafRenderer::new);
        event.registerEntityRenderer(ModEntities.DOUGH_BLOB.get(), DoughBlobRenderer::new);
    }

    private static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DoughBlobLayer.LOCATION, DoughBlobLayer::create);
    }

    private static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(PatternTooltip.class, ClientPatternTooltip::new);
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> Tints.jarBlock(level, pos, tint), ModBlocks.STARTER_JAR.get());
        event.register((state, level, pos, tint) -> Tints.rawLoafBlock(level, pos), ModBlocks.RAW_LOAF.get());
        event.register((state, level, pos, tint) -> Tints.loafBlock(level, pos), ModBlocks.SOURDOUGH_LOAF.get());
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(Tints::jarItem, ModItems.STARTER_JAR.get());
        event.register(Tints::bowlItem, ModItems.STARTER_BOWL.get());
        event.register(Tints::rawLoafItem, ModItems.RAW_LOAF.get());
        event.register(Tints::loafItem, ModItems.SOURDOUGH_LOAF.get(), ModItems.SOURDOUGH_SLICE.get(), ModItems.SOURDOUGH_PANCAKES.get());
    }

    private static void leaveServer(ClientPlayerNetworkEvent.LoggingOut event) {
        Config.use(Config.local());
    }
}
