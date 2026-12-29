package dev.startersdelight.compat;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.Codec;
import dev.startersdelight.StartersDelight;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One thing an item stack can remember. NBT here, a data component since Minecraft 1.20.5. */
public final class ItemData<T> {
    private static final String ROOT = StartersDelight.MOD_ID;

    private final String name;
    private final Codec<T> codec;
    /** Items get drawn many times per second, so every tag is only decoded once. The keys are compared by identity. */
    private final Map<Tag, T> decoded = new MapMaker().weakKeys().makeMap();

    private ItemData(String name, Codec<T> codec) {
        this.name = name;
        this.codec = codec;
    }

    public static <T> ItemData<T> create(String name, Codec<T> codec) {
        return new ItemData<>(name, codec);
    }

    @Nullable
    public T get(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT);
        Tag tag = root == null ? null : root.get(name);
        return tag == null ? null : decoded.computeIfAbsent(tag, t -> codec.parse(NbtOps.INSTANCE, t).result().orElse(null));
    }

    public T getOr(ItemStack stack, T fallback) {
        T value = get(stack);
        return value == null ? fallback : value;
    }

    public boolean has(ItemStack stack) {
        return get(stack) != null;
    }

    public void set(ItemStack stack, T value) {
        codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(tag -> stack.getOrCreateTagElement(ROOT).put(name, tag));
    }

    public void remove(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT);
        if (root == null) return;
        root.remove(name);
        // An empty tag would keep the item from stacking with new ones.
        if (root.isEmpty()) stack.removeTagKey(ROOT);
    }

    /** A new item that remembers this. */
    public ItemStack on(Item item, T value) {
        ItemStack stack = new ItemStack(item);
        set(stack, value);
        return stack;
    }
}
