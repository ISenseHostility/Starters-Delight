package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.startersdelight.Config;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * The identity of a starter. This is what gets passed on when somebody shares a scoop.
 *
 * @param name     name given by a player, or empty
 * @param caughtBy player who caught it, or empty if unknown
 * @param origin   biome it was caught in
 */
public record Culture(Strain strain, long ageTicks, String name, String caughtBy, Optional<ResourceLocation> origin) {
    public static final Codec<Culture> CODEC = RecordCodecBuilder.create(i -> i.group(
            Strain.CODEC.fieldOf("strain").forGetter(Culture::strain),
            Codec.LONG.optionalFieldOf("age", 0L).forGetter(Culture::ageTicks),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Culture::name),
            Codec.STRING.optionalFieldOf("caught_by", "").forGetter(Culture::caughtBy),
            ResourceLocation.CODEC.optionalFieldOf("origin").forGetter(Culture::origin)
    ).apply(i, Culture::new));

    public static final StreamCodec<ByteBuf, Culture> STREAM_CODEC = StreamCodec.composite(
            Strain.STREAM_CODEC, Culture::strain,
            ByteBufCodecs.VAR_LONG, Culture::ageTicks,
            ByteBufCodecs.STRING_UTF8, Culture::name,
            ByteBufCodecs.STRING_UTF8, Culture::caughtBy,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), Culture::origin,
            Culture::new);

    public static Culture of(Strain strain, int days) {
        return new Culture(strain, (long) days * Config.TICKS_PER_DAY, "", "", Optional.empty());
    }

    public long days() {
        return ageTicks / Config.TICKS_PER_DAY;
    }

    public Maturity maturity() {
        return Maturity.ofDays(days());
    }

    public Culture withAge(long ticks) {
        return new Culture(strain, ticks, name, caughtBy, origin);
    }

    public Culture withName(String newName) {
        return new Culture(strain, ageTicks, newName, caughtBy, origin);
    }

    /** Age rounded down to whole days, so scoops taken on the same day stack. */
    public Culture forSharing() {
        return withAge(days() * Config.TICKS_PER_DAY);
    }

    public LoafData toLoaf() {
        return new LoafData(strain, maturity(), name, 0L);
    }

    public Component displayName() {
        return name.isEmpty() ? Component.translatable("starter.startersdelight.unnamed") : Component.literal(name);
    }

    public void addTooltip(List<Component> tooltip) {
        tooltip.add(Component.translatable("tooltip.startersdelight.strain", strain.displayName()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.startersdelight.age", days(), maturity().displayName()).withStyle(ChatFormatting.GRAY));
        origin.ifPresent(biome -> {
            Component biomeName = Component.translatable(biome.toLanguageKey("biome"));
            tooltip.add((caughtBy.isEmpty()
                    ? Component.translatable("tooltip.startersdelight.origin", biomeName)
                    : Component.translatable("tooltip.startersdelight.origin_by", biomeName, caughtBy)).withStyle(ChatFormatting.DARK_GRAY));
        });
    }
}
