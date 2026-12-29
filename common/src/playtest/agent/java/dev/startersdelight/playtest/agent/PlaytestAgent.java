package dev.startersdelight.playtest.agent;

import java.lang.instrument.Instrumentation;

/** Starts the playtest as soon as the game is loaded. Works with every mod loader, because none of them is involved. */
public final class PlaytestAgent {
    private PlaytestAgent() {}

    public static void premain(String arguments, Instrumentation instrumentation) {
        Thread thread = new Thread(() -> waitForGame(instrumentation), "Playtest");
        thread.setDaemon(true);
        thread.start();
    }

    private static void waitForGame(Instrumentation instrumentation) {
        try {
            while (true) {
                Thread.sleep(500);
                for (Class<?> loaded : instrumentation.getAllLoadedClasses()) {
                    if (!loaded.getName().equals("net.minecraft.client.Minecraft")) continue;
                    // Has to come first: Forge looks at this while it changes classes, and the next line may load some.
                    Thread.currentThread().setContextClassLoader(loaded.getClassLoader());
                    if (loaded.getMethod("getInstance").invoke(null) == null) continue;
                    // Runs the playtest on this thread. It only returns when it is done.
                    Class.forName("dev.startersdelight.playtest.Playtest", true, loaded.getClassLoader()).getMethod("run").invoke(null);
                    return;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            Runtime.getRuntime().halt(1);
        }
    }
}
