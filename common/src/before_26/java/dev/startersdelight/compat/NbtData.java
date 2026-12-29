package dev.startersdelight.compat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Reads and writes saved data as plain NBT. */
record NbtData(CompoundTag tag, DynamicOps<Tag> ops) implements SaveReader, SaveWriter {
    @Override
    public <T> Optional<T> read(String key, Codec<T> codec) {
        Tag entry = tag.get(key);
        return entry == null ? Optional.empty() : codec.parse(ops, entry).result();
    }

    @Override
    public <T> void write(String key, Codec<T> codec, T value) {
        codec.encodeStart(ops, value).result().ifPresent(entry -> tag.put(key, entry));
    }
}
