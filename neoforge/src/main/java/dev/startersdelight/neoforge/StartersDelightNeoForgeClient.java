package dev.startersdelight.neoforge;

import dev.startersdelight.Config;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.client.ClientPatternTooltip;
import dev.startersdelight.client.ClientProxy;
import dev.startersdelight.client.DoughBlobLayer;
import dev.startersdelight.client.ScoringScreen;
import dev.startersdelight.item.PatternTooltip;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = StartersDelight.MOD_ID, dist = Dist.CLIENT)
public final class StartersDelightNeoForgeClient {
    public StartersDelightNeoForgeClient(IEventBus modBus) {
        ClientProxy.connect(() -> Minecraft.getInstance().level, pos -> NeoForgeLooks.open(new ScoringScreen(pos)));
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class,
                event -> event.registerLayerDefinition(DoughBlobLayer.LOCATION, DoughBlobLayer::create));
        modBus.addListener(RegisterClientTooltipComponentFactoriesEvent.class, event -> event.register(PatternTooltip.class, ClientPatternTooltip::new));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> Config.use(Config.local()));
        NeoForgeLooks.register(modBus);
    }
}
