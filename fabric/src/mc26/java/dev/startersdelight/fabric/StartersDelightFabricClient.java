package dev.startersdelight.fabric;

import dev.startersdelight.client.BlockTints;
import dev.startersdelight.client.ClientPatternTooltip;
import dev.startersdelight.client.ClientProxy;
import dev.startersdelight.client.DoughBlobLayer;
import dev.startersdelight.client.ScoringScreen;
import dev.startersdelight.item.PatternTooltip;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.Minecraft;

public final class StartersDelightFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientProxy.connect(() -> Minecraft.getInstance().level, pos -> FabricLooks.open(new ScoringScreen(pos)));
        FabricClientNetwork.register();
        FabricLooks.register();
        ModelLayerRegistry.registerModelLayer(DoughBlobLayer.LOCATION, DoughBlobLayer::create);
        ClientTooltipComponentCallback.EVENT.register(data -> data instanceof PatternTooltip tooltip ? new ClientPatternTooltip(tooltip) : null);
        BlockTints.register(BlockColorRegistry::register);
    }
}
