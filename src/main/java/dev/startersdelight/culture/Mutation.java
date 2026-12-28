package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** A lucky accident when two starters are merged. Once a family has one, it is passed on. */
public enum Mutation implements StringRepresentable {
    /** Gets hungry, sour and restless half as fast. */
    HARDY("hardy", 2.0F, 1.0F, 1.0F),
    /** Dough rises twice as fast. */
    LIVELY("lively", 1.0F, 2.0F, 1.0F),
    /** Bread works half as strong again. */
    POTENT("potent", 1.0F, 1.0F, 1.5F);

    public static final Codec<Mutation> CODEC = StringRepresentable.fromEnum(Mutation::values);
    public static final StreamCodec<ByteBuf, Mutation> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Mutation::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Mutation::ordinal);

    private final String name;
    private final float patience;
    private final float riseSpeed;
    private final float breadStrength;

    Mutation(String name, float patience, float riseSpeed, float breadStrength) {
        this.name = name;
        this.patience = patience;
        this.riseSpeed = riseSpeed;
        this.breadStrength = breadStrength;
    }

    /** How much longer the starter copes without food. */
    public float patience() {
        return patience;
    }

    public float riseSpeed() {
        return riseSpeed;
    }

    public float breadStrength() {
        return breadStrength;
    }

    public Component displayName() {
        return Component.translatable("mutation.startersdelight." + name).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    public Component description() {
        return Component.translatable("mutation.startersdelight." + name + ".description").withStyle(ChatFormatting.GRAY);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
