package dev.startersdelight.fabric;

import dev.startersdelight.client.DoughBlobRenderer;
import dev.startersdelight.client.JarMood;
import dev.startersdelight.client.LoafRenderer;
import dev.startersdelight.client.StarterTint;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;

/** Renderers, colors and item variants. */
final class FabricLooks {
    private FabricLooks() {}

    static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }

    static void register() {
        BlockEntityRenderers.register(ModBlockEntities.LOAF.get(), LoafRenderer::new);
        EntityRendererRegistry.register(ModEntities.DOUGH_BLOB.get(), DoughBlobRenderer::new);
        ItemTintSources.ID_MAPPER.put(Mc.id("starter"), StarterTint.CODEC);
        RangeSelectItemModelProperties.ID_MAPPER.put(Mc.id("mood"), JarMood.CODEC);
    }
}
