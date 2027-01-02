package dev.startersdelight.fabric;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.compat.CuttingBoard;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.entity.DoughBlob;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.RegistryEntry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;

public final class StartersDelightFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        StartersDelight.init(new FabricPlatform());
        registerInto(BuiltInRegistries.REGISTRY);
        FabricVersion.registerTriggers();
        FabricDefaultAttributeRegistry.register(ModEntities.DOUGH_BLOB.get(), DoughBlob.attributes());
        Mc.afterRegistration();
        FabricNetwork.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> StartersDelight.platform().syncConfig(handler.getPlayer()));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                CuttingBoard.slice(player, level, hand, hit.getBlockPos()) ? InteractionResult.SUCCESS : InteractionResult.PASS);
    }

    /** Registers everything whose registry is part of this registry of registries. */
    static void registerInto(Registry<? extends Registry<?>> registries) {
        for (ResourceKey<? extends Registry<?>> key : RegistryEntry.registries()) {
            Registry<?> registry = FabricVersion.find(registries, key);
            if (registry != null) RegistryEntry.forEach(key, (name, value) -> register(registry, name, value));
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(Registry<T> registry, String name, Object value) {
        Registry.register(registry, Mc.id(name), (T) value);
    }
}
