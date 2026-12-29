package dev.startersdelight.forge;

import dev.startersdelight.registry.ModTriggers;
import net.minecraft.advancements.CriteriaTriggers;

/** Triggers of advancements are not in a registry yet. */
final class ForgeTriggers {
    private ForgeTriggers() {}

    static void register() {
        ModTriggers.ALL.forEach(trigger -> CriteriaTriggers.register(trigger.get()));
    }
}
