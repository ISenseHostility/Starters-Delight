package dev.startersdelight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** The only client class that common code may call, and only behind a client-side check. */
public final class ClientHooks {
    private ClientHooks() {}

    public static void openScoringScreen(BlockPos pos) {
        Minecraft.getInstance().setScreen(new ScoringScreen(pos));
    }
}
