package dev.startersdelight.fabric;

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
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.item.ItemProperties;

public final class StartersDelightFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientProxy.connect(() -> Minecraft.getInstance().level, pos -> Minecraft.getInstance().setScreen(new ScoringScreen(pos)));
        FabricClientNetwork.register();
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.STARTER_JAR.get(), RenderType.translucent());
        BlockEntityRenderers.register(ModBlockEntities.LOAF.get(), LoafRenderer::new);
        EntityRendererRegistry.register(ModEntities.DOUGH_BLOB.get(), DoughBlobRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(DoughBlobLayer.LOCATION, DoughBlobLayer::create);
        TooltipComponentCallback.EVENT.register(data -> data instanceof PatternTooltip tooltip ? new ClientPatternTooltip(tooltip) : null);
        ItemLooks.register(ItemProperties::register);

        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> Tints.jarBlock(level, pos, tint), ModBlocks.STARTER_JAR.get());
        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> Tints.rawLoafBlock(level, pos), ModBlocks.RAW_LOAF.get());
        ColorProviderRegistry.BLOCK.register((state, level, pos, tint) -> Tints.loafBlock(level, pos), ModBlocks.SOURDOUGH_LOAF.get());
        ColorProviderRegistry.ITEM.register(Tints::jarItem, ModItems.STARTER_JAR.get());
        ColorProviderRegistry.ITEM.register(Tints::bowlItem, ModItems.STARTER_BOWL.get());
        ColorProviderRegistry.ITEM.register(Tints::rawLoafItem, ModItems.RAW_LOAF.get());
        ColorProviderRegistry.ITEM.register(Tints::loafItem, ModItems.SOURDOUGH_LOAF.get(), ModItems.SOURDOUGH_SLICE.get(), ModItems.SOURDOUGH_PANCAKES.get());
    }
}
