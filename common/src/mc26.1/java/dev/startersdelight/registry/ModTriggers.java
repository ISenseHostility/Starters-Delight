package dev.startersdelight.registry;

import net.minecraft.advancements.criterion.PlayerTrigger;
import net.minecraft.core.registries.Registries;

/** Advancement triggers for things that no vanilla trigger can see. */
public final class ModTriggers {
    public static final RegistryEntry<PlayerTrigger> MERGED_STARTERS = trigger("merged_starters");
    public static final RegistryEntry<PlayerTrigger> STARTER_MUTATED = trigger("starter_mutated");
    public static final RegistryEntry<PlayerTrigger> CAUGHT_DOUGH_BLOB = trigger("caught_dough_blob");

    private ModTriggers() {}

    private static RegistryEntry<PlayerTrigger> trigger(String name) {
        return RegistryEntry.of(Registries.TRIGGER_TYPE, name, PlayerTrigger::new);
    }

    public static void init() {}
}
