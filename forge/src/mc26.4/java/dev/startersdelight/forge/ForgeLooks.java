package dev.startersdelight.forge;

import dev.startersdelight.client.ClientEntries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Renderers and item variants. */
final class ForgeLooks {
    private ForgeLooks() {}

    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    static void register() {
        ClientEntries.init();
    }
}
