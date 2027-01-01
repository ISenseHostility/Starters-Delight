package dev.startersdelight.neoforge;

import dev.startersdelight.client.DoughBlobRenderer;
import dev.startersdelight.client.ItemLooks;
import dev.startersdelight.client.LoafRenderer;
import dev.startersdelight.client.Tints;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Renderers, colors and item variants. */
final class NeoForgeLooks {
    private NeoForgeLooks() {}

    static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    static void register(IEventBus modBus) {
        modBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> ItemLooks.register(ItemProperties::register)));
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerBlockEntityRenderer(ModBlockEntities.LOAF.get(), LoafRenderer::new);
            event.registerEntityRenderer(ModEntities.DOUGH_BLOB.get(), DoughBlobRenderer::new);
        });
        modBus.addListener(RegisterColorHandlersEvent.Block.class, event -> {
            event.register((state, level, pos, tint) -> Tints.jarBlock(level, pos, tint), ModBlocks.STARTER_JAR.get());
            event.register((state, level, pos, tint) -> Tints.rawLoafBlock(level, pos), ModBlocks.RAW_LOAF.get());
            event.register((state, level, pos, tint) -> Tints.loafBlock(level, pos), ModBlocks.SOURDOUGH_LOAF.get());
        });
        modBus.addListener(RegisterColorHandlersEvent.Item.class, event -> {
            event.register(Tints::jarItem, ModItems.STARTER_JAR.get());
            event.register(Tints::bowlItem, ModItems.STARTER_BOWL.get());
            event.register(Tints::rawLoafItem, ModItems.RAW_LOAF.get());
            event.register(Tints::loafItem, ModItems.SOURDOUGH_LOAF.get(), ModItems.SOURDOUGH_SLICE.get(), ModItems.SOURDOUGH_PANCAKES.get());
        });
    }
}
