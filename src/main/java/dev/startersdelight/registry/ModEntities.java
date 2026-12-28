package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.entity.DoughBlob;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> REGISTER = DeferredRegister.create(Registries.ENTITY_TYPE, StartersDelight.MOD_ID);

    // MISC, because blobs only come out of jars and should not count towards any spawning limit.
    public static final DeferredHolder<EntityType<?>, EntityType<DoughBlob>> DOUGH_BLOB = REGISTER.register("dough_blob",
            id -> EntityType.Builder.of(DoughBlob::new, MobCategory.MISC).sized(0.7F, 0.6F).eyeHeight(0.35F).clientTrackingRange(8).build(id.toString()));

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(DOUGH_BLOB.get(), DoughBlob.attributes().build());
    }

    private ModEntities() {}
}
