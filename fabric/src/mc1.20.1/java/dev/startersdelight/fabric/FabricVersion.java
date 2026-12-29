package dev.startersdelight.fabric;

import dev.startersdelight.registry.ModTriggers;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.GameRules;

/** Things that Fabric does differently depending on the Minecraft version. */
final class FabricVersion {
    private FabricVersion() {}

    static Registry<?> find(Registry<? extends Registry<?>> registries, ResourceKey<? extends Registry<?>> key) {
        return registries.get(key.location());
    }

    static CreativeModeTab.Builder creativeTab() {
        return FabricItemGroup.builder();
    }

    static boolean mobGriefing(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    /** Triggers of advancements are not in a registry yet. */
    static void registerTriggers() {
        ModTriggers.ALL.forEach(trigger -> CriteriaTriggers.register(trigger.get()));
    }
}
