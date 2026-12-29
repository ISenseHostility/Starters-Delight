package dev.startersdelight.compat;

import com.mojang.serialization.Codec;
import dev.startersdelight.registry.RegistryEntry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One thing an item stack can remember. A data component here, NBT before Minecraft 1.20.5. */
public final class ItemData<T> {
    private static final long MAX_BYTES = 2097152L;

    private final RegistryEntry<DataComponentType<T>> type;

    private ItemData(RegistryEntry<DataComponentType<T>> type) {
        this.type = type;
    }

    public static <T> ItemData<T> create(String name, Codec<T> codec) {
        return new ItemData<>(RegistryEntry.of(Registries.DATA_COMPONENT_TYPE, name, () -> DataComponentType.<T>builder()
                .persistent(codec).networkSynchronized(ByteBufCodecs.fromCodec(codec, () -> NbtAccounter.create(MAX_BYTES))).build()));
    }

    DataComponentType<T> type() {
        return type.get();
    }

    @Nullable
    public T get(ItemStack stack) {
        return stack.get(type());
    }

    public T getOr(ItemStack stack, T fallback) {
        return stack.getOrDefault(type(), fallback);
    }

    public boolean has(ItemStack stack) {
        return stack.has(type());
    }

    public void set(ItemStack stack, T value) {
        stack.set(type(), value);
    }

    public void remove(ItemStack stack) {
        stack.remove(type());
    }

    /** A new item that remembers this. */
    public ItemStack on(Item item, T value) {
        ItemStack stack = new ItemStack(item);
        set(stack, value);
        return stack;
    }
}
