package dev.startersdelight.fabric;

import dev.startersdelight.client.ClientEntries;
import dev.startersdelight.client.Screens;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.Screen;

/** Renderers and item variants. */
final class FabricLooks {
    private FabricLooks() {}

    static void open(Screen screen) {
        Screens.open(screen);
    }

    static void register() {
        ClientEntries.init();
        StartersDelightFabric.registerInto(BuiltInClientRegistries.REGISTRY);
    }
}
