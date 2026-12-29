package dev.startersdelight.forge;

import dev.startersdelight.client.DoughBlobRenderer;
import dev.startersdelight.client.JarMood;
import dev.startersdelight.client.LoafRenderer;
import dev.startersdelight.client.StarterTint;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraftforge.client.event.EntityRenderersEvent;

/** Renderers, colors and item variants. */
final class ForgeLooks {
    private ForgeLooks() {}

    static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    static void register() {
        EntityRenderersEvent.RegisterRenderers.BUS.addListener(event -> {
            event.registerBlockEntityRenderer(ModBlockEntities.LOAF.get(), LoafRenderer::new);
            event.registerEntityRenderer(ModEntities.DOUGH_BLOB.get(), DoughBlobRenderer::new);
        });
        ItemTintSources.ID_MAPPER.put(Mc.id("starter"), StarterTint.CODEC);
        RangeSelectItemModelProperties.ID_MAPPER.put(Mc.id("mood"), JarMood.CODEC);
    }
}
