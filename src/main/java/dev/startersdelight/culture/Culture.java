package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.startersdelight.Config;
import dev.startersdelight.culture.Lineage.Parent;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/**
 * The identity of a starter. This is what gets passed on when somebody shares a scoop.
 *
 * @param name name given by a player, or empty
 */
public record Culture(Genes genes, long ageTicks, String name, Lineage lineage) {
    public static final Codec<Culture> CODEC = RecordCodecBuilder.create(i -> i.group(
            Genes.CODEC.forGetter(Culture::genes),
            Codec.LONG.optionalFieldOf("age", 0L).forGetter(Culture::ageTicks),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Culture::name),
            Lineage.CODEC.forGetter(Culture::lineage)
    ).apply(i, Culture::new));

    public static final StreamCodec<ByteBuf, Culture> STREAM_CODEC = StreamCodec.composite(
            Genes.STREAM_CODEC, Culture::genes,
            ByteBufCodecs.VAR_LONG, Culture::ageTicks,
            ByteBufCodecs.STRING_UTF8, Culture::name,
            Lineage.STREAM_CODEC, Culture::lineage,
            Culture::new);

    public static Culture of(Strain strain, int days) {
        return new Culture(Genes.of(strain), (long) days * Config.TICKS_PER_DAY, "", Lineage.UNKNOWN);
    }

    public long days() {
        return ageTicks / Config.TICKS_PER_DAY;
    }

    public Maturity maturity() {
        return Maturity.ofDays(days());
    }

    public Culture withAge(long ticks) {
        return new Culture(genes, ticks, name, lineage);
    }

    public Culture withName(String newName) {
        return new Culture(genes, ageTicks, newName, lineage);
    }

    public Culture withGenes(Genes newGenes) {
        return new Culture(newGenes, ageTicks, name, lineage);
    }

    public Culture withGiftFrom(String player) {
        return new Culture(genes, ageTicks, name, lineage.withGiftFrom(player));
    }

    /** Age rounded down to whole days, so scoops taken on the same day stack. */
    public Culture forSharing() {
        return withAge(days() * Config.TICKS_PER_DAY);
    }

    public LoafData toLoaf() {
        return new LoafData(genes, maturity(), name, 0L);
    }

    // The three deadlines of a starter, counted from its last feeding.

    public long hungryTicks() {
        return Math.round(Config.hungryTicks() * (double) genes.patience());
    }

    public long sourTicks() {
        return Math.round(Config.sourTicks() * (double) genes.patience());
    }

    public long escapeTicks() {
        return Math.round(Config.escapeTicks() * (double) genes.patience());
    }

    /**
     * Stirs a scoop of another starter into this one. The result keeps this name, gets the average age of both, and
     * may mutate if neither side brings a mutation. Empty if the scoop has nothing new to offer.
     */
    public Optional<Culture> mergedWith(Culture scoop, RandomSource random, double mutationChance) {
        Genes merged = genes.mergedWith(scoop.genes);
        if (merged.equals(genes)) return Optional.empty();
        if (merged.mutation().isEmpty() && random.nextDouble() < mutationChance) {
            merged = merged.withMutation(Util.getRandom(Mutation.values(), random));
        }
        Lineage family = lineage.withParents(new Parent(name, genes.main()), new Parent(scoop.name, scoop.genes.main()));
        return Optional.of(new Culture(merged, (ageTicks + scoop.ageTicks) / 2, name, family));
    }

    /** Like {@link #displayName()}, but tells unnamed starters apart by their strain. */
    public Component familyName() {
        return new Parent(name, genes.main()).displayName();
    }

    public Component displayName() {
        return name.isEmpty() ? Component.translatable("starter.startersdelight.unnamed") : Component.literal(name);
    }

    public void addTooltip(List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.startersdelight.strain", genes.strainNames()).withStyle(ChatFormatting.GRAY));
        genes.mutation().ifPresent(m -> tooltip.add(
                Component.translatable("tooltip.startersdelight.mutation", m.displayName(), m.description()).withStyle(ChatFormatting.GRAY)));
        tooltip.add(Component.translatable("tooltip.startersdelight.age", days(), maturity().displayName()).withStyle(ChatFormatting.GRAY));
        lineage.addTooltip(tooltip);
    }
}
