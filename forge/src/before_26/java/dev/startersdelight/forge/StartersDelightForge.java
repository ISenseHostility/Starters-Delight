package dev.startersdelight.forge;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.compat.CuttingBoard;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.entity.DoughBlob;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.RegistryEntry;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

@Mod(StartersDelight.MOD_ID)
public final class StartersDelightForge {
    /** Without parameters, because NeoForge for Minecraft 1.20.1 does not know them yet. */
    @SuppressWarnings("removal")
    public StartersDelightForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        StartersDelight.init(new ForgePlatform());
        ForgeNetwork.register();
        modBus.addListener(StartersDelightForge::registerEntries);
        modBus.addListener(StartersDelightForge::registerAttributes);
        modBus.addListener(StartersDelightForge::setup);
        MinecraftForge.EVENT_BUS.addListener(StartersDelightForge::playerJoined);
        MinecraftForge.EVENT_BUS.addListener(StartersDelightForge::blockUsed);
        if (FMLEnvironment.dist.isClient()) StartersDelightForgeClient.register(modBus);
    }

    private static void registerEntries(RegisterEvent event) {
        RegistryEntry.forEach(event.getRegistryKey(), (name, value) -> register(event, name, value));
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(RegisterEvent event, String name, Object value) {
        event.register((ResourceKey<? extends Registry<T>>) event.getRegistryKey(), Mc.id(name), () -> (T) value);
    }

    private static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.DOUGH_BLOB.get(), DoughBlob.attributes().build());
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ForgeTriggers.register();
            Mc.afterRegistration();
        });
    }

    private static void playerJoined(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) StartersDelight.platform().syncConfig(player);
    }

    private static void blockUsed(PlayerInteractEvent.RightClickBlock event) {
        if (!CuttingBoard.slice(event.getEntity(), event.getLevel(), event.getHand(), event.getPos())) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
