package dev.startersdelight.registry;

import dev.startersdelight.compat.Mc;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.advancements.critereon.PlayerTrigger;

/** Advancement triggers for things that no vanilla trigger can see. */
public final class ModTriggers {
    public static final Supplier<PlayerTrigger> MERGED_STARTERS = trigger("merged_starters");
    public static final Supplier<PlayerTrigger> STARTER_MUTATED = trigger("starter_mutated");
    public static final Supplier<PlayerTrigger> CAUGHT_DOUGH_BLOB = trigger("caught_dough_blob");

    /** Triggers are not in a normal registry in this Minecraft version, so the loaders add them on their own. */
    public static final List<Supplier<PlayerTrigger>> ALL = List.of(MERGED_STARTERS, STARTER_MUTATED, CAUGHT_DOUGH_BLOB);

    private ModTriggers() {}

    private static Supplier<PlayerTrigger> trigger(String name) {
        PlayerTrigger trigger = new PlayerTrigger(Mc.id(name));
        return () -> trigger;
    }

    public static void init() {}
}
