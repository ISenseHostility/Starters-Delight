package dev.startersdelight.culture;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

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
        return second.map(other -> mix(color, 0xFF000000 | other.color(), 1 / 3.0F)).orElse(color);
    }

    /** Halfway between {@link #color()} and white, for raw dough and cloth. */
    public int paleColor() {
        return mix(color(), 0xFFFFFFFF, 0.5F);
    }

    private static int mix(int from, int to, float amount) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 0xFF;
            int b = to >>> shift & 0xFF;
            result |= Math.round(a + (b - a) * amount) << shift;
        }
        return result;
    }

    public Component strainNames() {
        return second.<Component>map(other -> Component.translatable("strain.startersdelight.pair", main.displayName(), other.displayName()))
                .orElse(main.displayName());
    }

    public void addTraits(Consumer<Component> tooltip) {
        tooltip.accept(main.traitDescription());
        second.ifPresent(other -> tooltip.accept(
                Component.translatable("tooltip.startersdelight.second_trait", other.traitDescription()).withStyle(ChatFormatting.GRAY)));
        mutation.ifPresent(m -> tooltip.accept(
                Component.translatable("tooltip.startersdelight.mutation", m.displayName(), m.description()).withStyle(ChatFormatting.GRAY)));
    }
}
