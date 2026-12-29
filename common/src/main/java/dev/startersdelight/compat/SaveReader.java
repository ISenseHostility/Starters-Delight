package dev.startersdelight.compat;

import com.mojang.serialization.Codec;
import java.util.Optional;

/** Saved data of a block or mob. Minecraft 26 replaced plain NBT tags with its own reader and writer. */
@FunctionalInterface
public interface SaveReader {
    /** Empty if there is no such entry, or if it cannot be read. */
    <T> Optional<T> read(String key, Codec<T> codec);
}
