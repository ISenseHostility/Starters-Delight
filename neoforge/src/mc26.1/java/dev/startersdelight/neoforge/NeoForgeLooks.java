package dev.startersdelight.neoforge;

import dev.startersdelight.client.BlockTints;
import dev.startersdelight.client.DoughBlobRenderer;
import dev.startersdelight.client.JarMood;
import dev.startersdelight.client.LoafRenderer;
import dev.startersdelight.client.StarterTint;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;

/** Renderers, colors and item variants. */
final class NeoForgeLooks {
    private NeoForgeLooks() {}

    static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    static void register(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            event.registerBlockEntityRenderer(ModBlockEntities.LOAF.get(), LoafRenderer::new);
            event.registerEntityRenderer(ModEntities.DOUGH_BLOB.get(), DoughBlobRenderer::new);
        });
        modBus.addListener(RegisterColorHandlersEvent.BlockTintSources.class, event -> BlockTints.register(event::register));
        modBus.addListener(RegisterColorHandlersEvent.ItemTintSources.class, event -> event.register(Mc.id("starter"), StarterTint.CODEC));
        modBus.addListener(RegisterRangeSelectItemModelPropertyEvent.class, event -> event.register(Mc.id("mood"), JarMood.CODEC));
    }
}
