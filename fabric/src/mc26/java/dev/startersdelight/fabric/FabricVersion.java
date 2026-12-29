package dev.startersdelight.fabric;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.gamerules.GameRules;

/** Things that Fabric does differently depending on the Minecraft version. */
final class FabricVersion {
    private FabricVersion() {}

    static Registry<?> find(Registry<? extends Registry<?>> registries, ResourceKey<? extends Registry<?>> key) {
        return registries.getValue(key.identifier());
    }

    static CreativeModeTab.Builder creativeTab() {
        return FabricCreativeModeTab.builder();
    }

    static boolean mobGriefing(ServerLevel level) {
        return level.getGameRules().get(GameRules.MOB_GRIEFING);
    }

    static void registerTriggers() {}
}
