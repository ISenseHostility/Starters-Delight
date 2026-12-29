package dev.startersdelight.client;

import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What shared code may ask of the client. Safe to load on a dedicated server, where nothing is connected to it. */
public final class ClientProxy {
    private static Supplier<Level> level = () -> null;
    private static Consumer<BlockPos> scoringScreen = pos -> {};

    private ClientProxy() {}

    public static void connect(Supplier<Level> clientLevel, Consumer<BlockPos> openScoringScreen) {
        level = clientLevel;
        scoringScreen = openScoringScreen;
    }

    /** The world the player is in, if there is one. */
    @Nullable
    public static Level level() {
        return level.get();
    }

    public static void openScoringScreen(BlockPos pos) {
        scoringScreen.accept(pos);
    }
}
