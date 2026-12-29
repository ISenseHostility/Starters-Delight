package dev.startersdelight.fabric;

import dev.startersdelight.client.ClientEntries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.Screen;

/** Renderers and item variants. */
final class FabricLooks {
    private FabricLooks() {}

    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    static void register() {
        ClientEntries.init();
        StartersDelightFabric.registerInto(BuiltInClientRegistries.REGISTRY);
    }
}
