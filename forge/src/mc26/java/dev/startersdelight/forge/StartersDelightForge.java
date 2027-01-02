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
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

@Mod(StartersDelight.MOD_ID)
public final class StartersDelightForge {
    public StartersDelightForge(FMLJavaModLoadingContext context) {
        StartersDelight.init(new ForgePlatform());
        ForgeNetwork.register();
        RegisterEvent.getBus(context.getModBusGroup()).addListener(event ->
                RegistryEntry.forEach(event.getRegistryKey(), (name, value) -> register(event, name, value)));
        EntityAttributeCreationEvent.BUS.addListener(event -> event.put(ModEntities.DOUGH_BLOB.get(), DoughBlob.attributes().build()));
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> {
            if (event.getEntity() instanceof ServerPlayer player) StartersDelight.platform().syncConfig(player);
        });
        PlayerInteractEvent.RightClickBlock.BUS.addListener(event -> {
            if (!CuttingBoard.slice(event.getEntity(), event.getLevel(), event.getHand(), event.getPos())) return false;
            event.setCancellationResult(InteractionResult.SUCCESS);
            return true; // Nobody else gets to see the click
        });
        if (FMLEnvironment.dist.isClient()) StartersDelightForgeClient.register(context.getModBusGroup());
    }

    @SuppressWarnings("unchecked")
    private static <T> void register(RegisterEvent event, String name, Object value) {
        event.register((ResourceKey<? extends Registry<T>>) event.getRegistryKey(), Mc.id(name), () -> (T) value);
    }
}
