package dev.startersdelight.client;

import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.entity.DoughBlob;
import dev.startersdelight.registry.RegistryEntry;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** The client has registries of its own since Minecraft 26.2. Renderers go by the name of the block entity or entity. */
public final class ClientEntries {
    private ClientEntries() {}

    public static void init() {
        RegistryEntry.of(ClientRegistries.BLOCK_ENTITY_RENDERER, "loaf",
                () -> (BlockEntityRendererProvider<?, ?>) (BlockEntityRendererProvider<LoafBlockEntity, LoafRenderer.State>) LoafRenderer::new);
        RegistryEntry.of(ClientRegistries.ENTITY_RENDERER, "dough_blob",
                () -> (EntityRendererProvider<?>) (EntityRendererProvider<DoughBlob>) DoughBlobRenderer::new);
        RegistryEntry.of(ClientRegistries.ITEM_TINT_SOURCE_TYPE, "starter", () -> StarterTint.CODEC);
        RegistryEntry.of(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, "mood", () -> JarMood.CODEC);
    }
}
