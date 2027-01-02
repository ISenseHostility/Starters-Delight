package dev.startersdelight.neoforge;

import dev.startersdelight.Config;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.compat.CuttingBoard;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.entity.DoughBlob;
import dev.startersdelight.network.ConfigPayload;
import dev.startersdelight.network.ScoreLoafPayload;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.RegistryEntry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(StartersDelight.MOD_ID)
public final class StartersDelightNeoForge {
    public StartersDelightNeoForge(IEventBus modBus) {
        StartersDelight.init(new NeoForgePlatform());
        modBus.addListener(RegisterEvent.class, event -> RegistryEntry.forEach(event.getRegistryKey(), (name, value) -> register(event, name, value)));
        modBus.addListener(EntityAttributeCreationEvent.class, event -> event.put(ModEntities.DOUGH_BLOB.get(), DoughBlob.attributes().build()));
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(Mc::afterRegistration));
        modBus.addListener(RegisterPayloadHandlersEvent.class, StartersDelightNeoForge::registerPackets);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) StartersDelight.platform().syncConfig(player);
        });
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.RightClickBlock.class, event -> {
            if (!CuttingBoard.slice(event.getEntity(), event.getLevel(), event.getHand(), event.getPos())) return;
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(RegisterEvent event, String name, Object value) {
        event.register((ResourceKey<? extends Registry<T>>) event.getRegistryKey(), Mc.id(name), () -> (T) value);
    }

    private static void registerPackets(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(ScoreLoafPayload.TYPE, ScoreLoafPayload.CODEC, (payload, context) -> payload.packet().apply(context.player()))
                .playToClient(ConfigPayload.TYPE, ConfigPayload.CODEC, (payload, context) -> Config.use(payload.values()));
    }
}
