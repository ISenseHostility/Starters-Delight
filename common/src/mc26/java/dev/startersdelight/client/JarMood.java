package dev.startersdelight.client;

import com.mojang.serialization.MapCodec;
import dev.startersdelight.item.StarterJarItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** How the starter in a jar feels, as a number for item definitions: {"property": "startersdelight:mood"}. */
public record JarMood() implements RangeSelectItemModelProperty {
    public static final MapCodec<JarMood> CODEC = MapCodec.unit(new JarMood());

    @Override
    public float get(ItemStack stack, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        return StarterJarItem.mood(stack, level != null ? level : ClientProxy.level()).ordinal() / 10.0F;
    }

    @Override
    public MapCodec<JarMood> type() {
        return CODEC;
    }
}
