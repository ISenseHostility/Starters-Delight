package dev.startersdelight.forge;

import dev.startersdelight.Config;
import dev.startersdelight.client.BlockTints;
import dev.startersdelight.client.ClientPatternTooltip;
import dev.startersdelight.client.ClientProxy;
import dev.startersdelight.client.DoughBlobLayer;
import dev.startersdelight.client.ScoringScreen;
import dev.startersdelight.item.PatternTooltip;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;

/** Only for the client. */
final class StartersDelightForgeClient {
    private StartersDelightForgeClient() {}

    static void register(BusGroup modBus) {
        ClientProxy.connect(() -> Minecraft.getInstance().level, pos -> ForgeLooks.open(new ScoringScreen(pos)));
        EntityRenderersEvent.RegisterLayerDefinitions.BUS.addListener(event -> event.registerLayerDefinition(DoughBlobLayer.LOCATION, DoughBlobLayer::create));
        RegisterClientTooltipComponentFactoriesEvent.BUS.addListener(event -> event.register(PatternTooltip.class, ClientPatternTooltip::new));
        RegisterColorHandlersEvent.Block.BUS.addListener(event -> BlockTints.register(event::register));
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> Config.use(Config.local()));
        ForgeLooks.register();
    }
}
