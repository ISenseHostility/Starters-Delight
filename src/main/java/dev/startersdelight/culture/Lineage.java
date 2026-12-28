package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Where a starter comes from. Only for the story, it has no effect on the bread.
 *
 * @param caughtBy player who caught it, or empty if unknown
 * @param origin   biome it was caught in
 * @param giftFrom player who last gave it to somebody else, or empty
 * @param parents  the two starters of the last merge, or none
 */
public record Lineage(String caughtBy, Optional<ResourceLocation> origin, String giftFrom, List<Parent> parents) {
    public static final Lineage UNKNOWN = new Lineage("", Optional.empty(), "", List.of());

    public static final MapCodec<Lineage> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("caught_by", "").forGetter(Lineage::caughtBy),
            ResourceLocation.CODEC.optionalFieldOf("origin").forGetter(Lineage::origin),
            Codec.STRING.optionalFieldOf("gift_from", "").forGetter(Lineage::giftFrom),
            Parent.CODEC.listOf(0, 2).optionalFieldOf("parents", List.of()).forGetter(Lineage::parents)
    ).apply(i, Lineage::new));

    public static final StreamCodec<ByteBuf, Lineage> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Lineage::caughtBy,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), Lineage::origin,
            ByteBufCodecs.STRING_UTF8, Lineage::giftFrom,
            Parent.STREAM_CODEC.apply(ByteBufCodecs.list(2)), Lineage::parents,
            Lineage::new);

    public static Lineage caught(String player, Optional<ResourceLocation> biome) {
        return new Lineage(player, biome, "", List.of());
    }

    public Lineage withGiftFrom(String player) {
        return new Lineage(caughtBy, origin, player, parents);
    }

    public Lineage withParents(Parent first, Parent second) {
        return new Lineage(caughtBy, origin, giftFrom, List.of(first, second));
    }

    public void addTooltip(List<Component> tooltip) {
        if (parents.size() == 2) {
            tooltip.add(Component.translatable("tooltip.startersdelight.parents", parents.get(0).displayName(), parents.get(1).displayName())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        origin.ifPresent(biome -> {
            Component biomeName = Component.translatable(biome.toLanguageKey("biome"));
            tooltip.add((caughtBy.isEmpty()
                    ? Component.translatable("tooltip.startersdelight.origin", biomeName)
                    : Component.translatable("tooltip.startersdelight.origin_by", biomeName, caughtBy)).withStyle(ChatFormatting.DARK_GRAY));
        });
        if (!giftFrom.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.startersdelight.gift_from", giftFrom).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    /** One side of a merge. Unnamed starters are remembered by their strain. */
    public record Parent(String name, Strain strain) {
        public static final Codec<Parent> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("name", "").forGetter(Parent::name),
                Strain.CODEC.fieldOf("strain").forGetter(Parent::strain)
        ).apply(i, Parent::new));

        public static final StreamCodec<ByteBuf, Parent> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Parent::name,
                Strain.STREAM_CODEC, Parent::strain,
                Parent::new);

        public Component displayName() {
            return name.isEmpty()
                    ? Component.translatable("starter.startersdelight.wild", strain.displayName())
                    : Component.literal(name);
        }
    }
}
