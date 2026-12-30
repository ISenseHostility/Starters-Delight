package dev.startersdelight.forge;

import dev.startersdelight.client.ClientEntries;
import dev.startersdelight.client.Screens;
import net.minecraft.client.gui.screens.Screen;

/** Renderers and item variants. */
final class ForgeLooks {
    private ForgeLooks() {}

    static void open(Screen screen) {
        Screens.open(screen);
    }

    static void register() {
        ClientEntries.init();
    }
}
