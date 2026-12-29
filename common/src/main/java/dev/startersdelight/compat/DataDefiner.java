package dev.startersdelight.compat;

import net.minecraft.network.syncher.EntityDataAccessor;

/** Sets the starting values of entity data that is synced to clients. */
@FunctionalInterface
public interface DataDefiner {
    <T> void define(EntityDataAccessor<T> key, T value);
}
