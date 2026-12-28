package dev.startersdelight.culture;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.FastColor;

/**
 * What a starter can do: a main strain, maybe a second one from a merge, and maybe a mutation.
 *
 * <p>Stored flat next to the other fields, so starters and loaves saved by version 0.1.0 still load.
 */
public record Genes(Strain main, Optional<Strain> second, Optional<Mutation> mutation) {
    public static final MapCodec<Genes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Strain.CODEC.fieldOf("strain").forGetter(Genes::main),
            Strain.CODEC.optionalFieldOf("second_strain").forGetter(Genes::second),
            Mutation.CODEC.optionalFieldOf("mutation").forGetter(Genes::mutation)
    ).apply(i, Genes::new));

    public static final StreamCodec<ByteBuf, Genes> STREAM_CODEC = StreamCodec.composite(
            Strain.STREAM_CODEC, Genes::main,
            ByteBufCodecs.optional(Strain.STREAM_CODEC), Genes::second,
            ByteBufCodecs.optional(Mutation.STREAM_CODEC), Genes::mutation,
            Genes::new);

    /** How much the second strain adds, compared to the main one. */
    public static final float SECOND_STRENGTH = 0.5F;

    public static Genes of(Strain strain) {
        return new Genes(strain, Optional.empty(), Optional.empty());
    }

    public Genes withMutation(Mutation newMutation) {
        return new Genes(main, second, Optional.of(newMutation));
    }

    /**
     * Stirs a scoop into this starter. The main strain always stays. The main strain of the scoop becomes the second
     * one, so players can steer the result. A mutation is inherited, and the one already in the jar wins.
     */
    public Genes mergedWith(Genes scoop) {
        Optional<Strain> newSecond = scoop.main != main
                ? Optional.of(scoop.main)
                : scoop.second.filter(strain -> strain != main).or(() -> second);
        return new Genes(main, newSecond, mutation.or(scoop::mutation));
    }

    public float riseSpeed() {
        float speed = second.map(other -> (main.riseSpeed() + other.riseSpeed()) / 2).orElse(main.riseSpeed());
        return speed * mutation.map(Mutation::riseSpeed).orElse(1.0F);
    }

    public float patience() {
        return mutation.map(Mutation::patience).orElse(1.0F);
    }

    public float breadStrength() {
        return mutation.map(Mutation::breadStrength).orElse(1.0F);
    }

    /** Opaque tint for the starter and for crust: mostly the main strain, with a third of the second. */
    public int color() {
        int color = 0xFF000000 | main.color();
        return second.map(other -> FastColor.ARGB32.lerp(1 / 3.0F, color, 0xFF000000 | other.color())).orElse(color);
    }

    /** Halfway between {@link #color()} and white, for raw dough and cloth. */
    public int paleColor() {
        return FastColor.ARGB32.lerp(0.5F, color(), 0xFFFFFFFF);
    }

    public Component strainNames() {
        return second.<Component>map(other -> Component.translatable("strain.startersdelight.pair", main.displayName(), other.displayName()))
                .orElse(main.displayName());
    }

    public void addTraits(List<Component> tooltip) {
        tooltip.add(main.traitDescription());
        second.ifPresent(other -> tooltip.add(
                Component.translatable("tooltip.startersdelight.second_trait", other.traitDescription()).withStyle(ChatFormatting.GRAY)));
        mutation.ifPresent(m -> tooltip.add(
                Component.translatable("tooltip.startersdelight.mutation", m.displayName(), m.description()).withStyle(ChatFormatting.GRAY)));
    }
}
