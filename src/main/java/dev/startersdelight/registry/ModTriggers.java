package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Advancement triggers for things that no vanilla trigger can see. */
public final class ModTriggers {
    public static final DeferredRegister<CriterionTrigger<?>> REGISTER = DeferredRegister.create(Registries.TRIGGER_TYPE, StartersDelight.MOD_ID);

    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> MERGED_STARTERS = REGISTER.register("merged_starters", PlayerTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> STARTER_MUTATED = REGISTER.register("starter_mutated", PlayerTrigger::new);
    public static final DeferredHolder<CriterionTrigger<?>, PlayerTrigger> CAUGHT_DOUGH_BLOB = REGISTER.register("caught_dough_blob", PlayerTrigger::new);

    private ModTriggers() {}
}
