package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a loaf remembers about its starter, plus the pattern carved on top.
 *
 * @param pattern 8x8 grid packed into one long, see {@link ScorePattern}. 0 means not carved.
 */
public record LoafData(Genes genes, Maturity maturity, String starterName, long pattern) {
    public static final LoafData DEFAULT = of(Strain.MEADOW, Maturity.YOUNG, "", 0L);

    public static final Codec<LoafData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Genes.CODEC.forGetter(LoafData::genes),
            Maturity.CODEC.optionalFieldOf("maturity", Maturity.YOUNG).forGetter(LoafData::maturity),
            Codec.STRING.optionalFieldOf("starter_name", "").forGetter(LoafData::starterName),
            Codec.LONG.optionalFieldOf("pattern", 0L).forGetter(LoafData::pattern)
    ).apply(i, LoafData::new));

    public static final StreamCodec<ByteBuf, LoafData> STREAM_CODEC = StreamCodec.composite(
            Genes.STREAM_CODEC, LoafData::genes,
            Maturity.STREAM_CODEC, LoafData::maturity,
            ByteBufCodecs.STRING_UTF8, LoafData::starterName,
            ScorePattern.STREAM_CODEC, LoafData::pattern,
            LoafData::new);

    public static LoafData of(Strain strain, Maturity maturity, String starterName, long pattern) {
        return new LoafData(Genes.of(strain), maturity, starterName, pattern);
    }

    public boolean isScored() {
        return pattern != 0L;
    }

    public LoafData withPattern(long newPattern) {
        return new LoafData(genes, maturity, starterName, newPattern);
    }

    public void addTooltip(List<Component> tooltip) {
        if (!starterName.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.startersdelight.made_with", starterName).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("tooltip.startersdelight.loaf_strain", maturity.displayName(), genes.strainNames())
                .withStyle(ChatFormatting.GRAY));
        genes.addTraits(tooltip);
    }
}
