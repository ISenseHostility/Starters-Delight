package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** How old a starter is, in steps that affect the bread. */
public enum Maturity implements StringRepresentable {
    YOUNG("young", 0, 1.0F, 0.25F),
    MATURE("mature", 7, 1.5F, 0.35F),
    OLD("old", 30, 2.0F, 0.45F),
    HEIRLOOM("heirloom", 100, 3.0F, 0.60F);

    public static final Codec<Maturity> CODEC = StringRepresentable.fromEnum(Maturity::values);
    public static final StreamCodec<ByteBuf, Maturity> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Maturity::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Maturity::ordinal);

    private final String name;
    private final int minDays;
    private final float durationMultiplier;
    private final float cureStrength;

    Maturity(String name, int minDays, float durationMultiplier, float cureStrength) {
        this.name = name;
        this.minDays = minDays;
        this.durationMultiplier = durationMultiplier;
        this.cureStrength = cureStrength;
    }

    public static Maturity ofDays(long days) {
        Maturity result = YOUNG;
        for (Maturity maturity : values()) {
            if (days >= maturity.minDays) result = maturity;
        }
        return result;
    }

    public int minDays() {
        return minDays;
    }

    public float durationMultiplier() {
        return durationMultiplier;
    }

    /** Fraction of a harmful effect's remaining time that bog bread removes. */
    public float cureStrength() {
        return cureStrength;
    }

    public Component displayName() {
        return Component.translatable("maturity.startersdelight." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
