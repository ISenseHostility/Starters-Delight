package dev.startersdelight.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Something this mod adds to the game. Created on first use, and handed to the loader when that asks for it. */
public final class RegistryEntry<T> implements Supplier<T> {
    private static final List<RegistryEntry<?>> ALL = new ArrayList<>();

    private final ResourceKey<? extends Registry<?>> registry;
    private final String name;
    private final Supplier<? extends T> factory;
    private T value;

    private RegistryEntry(ResourceKey<? extends Registry<?>> registry, String name, Supplier<? extends T> factory) {
        this.registry = registry;
        this.name = name;
        this.factory = factory;
    }

    public static <T> RegistryEntry<T> of(ResourceKey<? extends Registry<? super T>> registry, String name, Supplier<? extends T> factory) {
        RegistryEntry<T> entry = new RegistryEntry<>(registry, name, factory);
        ALL.add(entry);
        return entry;
    }

    /** Calls back with the name and the value of every entry that belongs into this registry. */
    public static void forEach(ResourceKey<?> registry, BiConsumer<String, Object> action) {
        for (RegistryEntry<?> entry : List.copyOf(ALL)) {
            if (entry.registry.equals(registry)) action.accept(entry.name, entry.get());
        }
    }

    /** Every registry that at least one entry belongs into. */
    public static List<ResourceKey<? extends Registry<?>>> registries() {
        List<ResourceKey<? extends Registry<?>>> result = new ArrayList<>();
        for (RegistryEntry<?> entry : ALL) {
            if (!result.contains(entry.registry)) result.add(entry.registry);
        }
        return result;
    }

    @Override
    public T get() {
        if (value == null) value = factory.get();
        return value;
    }
}
