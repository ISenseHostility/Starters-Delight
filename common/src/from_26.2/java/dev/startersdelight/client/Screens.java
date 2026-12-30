package dev.startersdelight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Opening a screen moved to another class in Minecraft 26.2. */
public final class Screens {
    private Screens() {}

    public static void open(Screen screen) {
        Minecraft.getInstance().gui.setScreen(screen);
    }
}
