package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

/** A kind of wild yeast. Where it is caught decides which one you get. */
public enum Strain implements StringRepresentable {
    MEADOW("meadow", 0xF4D58A, 1.0F, ChatFormatting.GOLD),
    FROST("frost", 0xDCEBF5, 1.0F, ChatFormatting.AQUA),
    BOG("bog", 0xB9C47E, 1.0F, ChatFormatting.DARK_GREEN),
    EMBER("ember", 0xE8925A, 10.0F, ChatFormatting.RED);

    public static final Codec<Strain> CODEC = StringRepresentable.fromEnum(Strain::values);
    public static final StreamCodec<ByteBuf, Strain> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Strain::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Strain::ordinal);

    /** Below this base temperature vanilla biomes are covered in snow or ice. */
    private static final float SNOWY_TEMPERATURE = 0.15F;

    private final String name;
    private final int color;
    private final float riseSpeed;
    private final ChatFormatting textColor;

    Strain(String name, int color, float riseSpeed, ChatFormatting textColor) {
        this.name = name;
        this.color = color;
        this.riseSpeed = riseSpeed;
        this.textColor = textColor;
    }

    public static Strain forBiome(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_NETHER)) return EMBER;
        if (biome.is(Tags.Biomes.IS_SWAMP)) return BOG;
        if (biome.value().getBaseTemperature() < SNOWY_TEMPERATURE) return FROST;
        return MEADOW;
    }

    /** Tint for the starter and for crust. */
    public int color() {
        return color;
    }

    /** Halfway between {@link #color()} and white, for raw dough. */
    public int paleColor() {
        return ((color & 0xFEFEFE) >> 1) + 0x7F7F7F;
    }

    public float riseSpeed() {
        return riseSpeed;
    }

    public Component displayName() {
        return Component.translatable("strain.startersdelight." + name).withStyle(textColor);
    }

    public Component traitDescription() {
        return Component.translatable("strain.startersdelight." + name + ".trait").withStyle(ChatFormatting.GRAY);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
