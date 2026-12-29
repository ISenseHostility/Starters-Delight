package dev.startersdelight.registry;

import dev.startersdelight.compat.Mc;
import dev.startersdelight.entity.DoughBlob;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;

public final class ModEntities {
    public static final RegistryEntry<EntityType<DoughBlob>> DOUGH_BLOB = RegistryEntry.of(Registries.ENTITY_TYPE, "dough_blob",
            () -> Mc.entityType("dough_blob", DoughBlob::new, 0.7F, 0.6F, 0.35F));

    private ModEntities() {}

    public static void init() {}
}
