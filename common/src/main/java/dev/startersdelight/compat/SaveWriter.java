package dev.startersdelight.compat;

import com.mojang.serialization.Codec;

/** The other half of {@link SaveReader}. */
@FunctionalInterface
public interface SaveWriter {
    <T> void write(String key, Codec<T> codec, T value);
}
