package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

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

    public static LoafData of(Strain strain, Maturity maturity, String starterName, long pattern) {
        return new LoafData(Genes.of(strain), maturity, starterName, pattern);
    }

    public boolean isScored() {
        return pattern != 0L;
    }

    public LoafData withPattern(long newPattern) {
        return new LoafData(genes, maturity, starterName, newPattern);
    }

    public void addTooltip(Consumer<Component> tooltip) {
        if (!starterName.isEmpty()) {
            tooltip.accept(Component.translatable("tooltip.startersdelight.made_with", starterName).withStyle(ChatFormatting.GRAY));
        }
        tooltip.accept(Component.translatable("tooltip.startersdelight.loaf_strain", maturity.displayName(), genes.strainNames())
                .withStyle(ChatFormatting.GRAY));
        genes.addTraits(tooltip);
    }
}
