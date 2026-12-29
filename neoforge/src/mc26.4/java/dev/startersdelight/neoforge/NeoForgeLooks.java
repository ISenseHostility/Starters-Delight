package dev.startersdelight.neoforge;

import dev.startersdelight.client.BlockTints;
import dev.startersdelight.client.ClientEntries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Renderers, colors and item variants. */
final class NeoForgeLooks {
    private NeoForgeLooks() {}

    static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }

    static void register(IEventBus modBus) {
        ClientEntries.init();
        modBus.addListener(RegisterColorHandlersEvent.BlockTintSources.class, event -> BlockTints.register(event::register));
    }
}
