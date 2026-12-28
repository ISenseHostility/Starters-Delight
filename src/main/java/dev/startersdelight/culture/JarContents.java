package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.startersdelight.Config;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * Everything inside a starter jar. Immutable, and free of level access so the rules stay easy to test.
 *
 * <p>Nothing here ticks. The jar only remembers when it was last looked at and catches up from there, which is why
 * starters keep living in unloaded chunks, chests and pockets.
 *
 * @param clock   for a batter: ticks spent fermenting. For a starter: ticks since it was last fed.
 * @param fill    1 to {@link #MAX_FILL}. Feeding adds one, taking a scoop removes one.
 * @param updated when {@link #clock} was last correct. Empty while a batter is being carried around.
 * @param keeper  player who mixed the batter
 */
public record JarContents(Stage stage, Optional<Culture> culture, long clock, int fill, Optional<WorldClock> updated, String keeper) {
    public static final int MAX_FILL = 4;
    public static final int SOUR_RESCUE_FLOUR = 3;

    public static final Codec<JarContents> CODEC = RecordCodecBuilder.<JarContents>create(i -> i.group(
            Stage.CODEC.fieldOf("stage").forGetter(JarContents::stage),
            Culture.CODEC.optionalFieldOf("culture").forGetter(JarContents::culture),
            Codec.LONG.optionalFieldOf("clock", 0L).forGetter(JarContents::clock),
            Codec.intRange(1, MAX_FILL).optionalFieldOf("fill", 1).forGetter(JarContents::fill),
            WorldClock.CODEC.optionalFieldOf("updated").forGetter(JarContents::updated),
            Codec.STRING.optionalFieldOf("keeper", "").forGetter(JarContents::keeper)
    ).apply(i, JarContents::new)).validate(contents -> contents.stage != Stage.STARTER || contents.culture.isPresent()
            ? DataResult.success(contents) : DataResult.error(() -> "A starter needs a culture"));

    public static final StreamCodec<ByteBuf, JarContents> STREAM_CODEC = StreamCodec.composite(
            Stage.STREAM_CODEC, JarContents::stage,
            ByteBufCodecs.optional(Culture.STREAM_CODEC), JarContents::culture,
            ByteBufCodecs.VAR_LONG, JarContents::clock,
            ByteBufCodecs.VAR_INT, JarContents::fill,
            ByteBufCodecs.optional(WorldClock.STREAM_CODEC), JarContents::updated,
            ByteBufCodecs.STRING_UTF8, JarContents::keeper,
            JarContents::new);

    public static JarContents water() {
        return new JarContents(Stage.WATER, Optional.empty(), 0L, 2, Optional.empty(), "");
    }

    public static JarContents batter(WorldClock now, String keeper) {
        return new JarContents(Stage.BATTER, Optional.empty(), 0L, 2, Optional.of(now), keeper);
    }

    public static JarContents starter(Culture culture, Optional<WorldClock> now) {
        return new JarContents(Stage.STARTER, Optional.of(culture), 0L, 2, now, "");
    }

    /** Lets the time since the last update pass. */
    public JarContents advance(WorldClock now, boolean asleep) {
        if (stage == Stage.WATER) return this;
        long elapsed = updated.map(since -> since.ticksUntil(now)).orElse(0L);
        if (asleep || elapsed == 0L) return with(culture, clock, fill, Optional.of(now));

        // A starter only grows older while it is not sour, so neglected ones cannot turn into heirlooms.
        Optional<Culture> aged = culture.map(c -> c.withAge(c.ageTicks() + Math.clamp(c.sourTicks() - clock, 0L, elapsed)));
        return with(aged, clock + elapsed, fill, Optional.of(now));
    }

    public boolean readyToCatch() {
        return stage == Stage.BATTER && clock >= Config.catchTicks();
    }

    /** Turns a finished batter into a starter. */
    public JarContents caught(Strain strain, Optional<ResourceLocation> biome) {
        Culture caught = new Culture(Genes.of(strain), 0L, "", Lineage.caught(keeper, biome));
        return new JarContents(Stage.STARTER, Optional.of(caught), 0L, fill, updated, "");
    }

    public Mood mood(boolean asleep) {
        return switch (stage) {
            case WATER -> Mood.WATER;
            case BATTER -> Mood.BATTER;
            case STARTER -> {
                Culture starter = culture.orElseThrow();
                if (clock >= starter.sourTicks()) yield Mood.SOUR;
                if (asleep) yield Mood.ASLEEP;
                yield clock >= starter.hungryTicks() ? Mood.HUNGRY : Mood.HAPPY;
            }
        };
    }

    public JarContents fed() {
        return with(culture, 0L, Math.min(MAX_FILL, fill + 1), updated);
    }

    public JarContents scooped() {
        return with(culture, clock, Math.max(1, fill - 1), updated);
    }

    /** Replaces the culture after a merge and adds the scoop to the jar. */
    public JarContents merged(Culture result) {
        return with(Optional.of(result), clock, Math.min(MAX_FILL, fill + 1), updated);
    }

    public JarContents withFill(int newFill) {
        return with(culture, clock, Math.clamp(newFill, 1, MAX_FILL), updated);
    }

    /** Neglected for so long that it climbs out of the jar. */
    public boolean wantsToEscape() {
        return stage == Stage.STARTER && Config.doughBlobs() && ticksUntilEscape() <= 0;
    }

    public long ticksUntilEscape() {
        return culture.map(c -> c.escapeTicks() - clock).orElse(Long.MAX_VALUE);
    }

    public JarContents renamed(String name) {
        return with(culture.map(c -> c.withName(name)), clock, fill, updated);
    }

    /** A carried batter pauses and starts over where it is put down, because the place decides the strain. */
    public JarContents forCarrying() {
        return stage == Stage.BATTER ? with(culture, 0L, fill, Optional.empty()) : this;
    }

    private JarContents with(Optional<Culture> newCulture, long newClock, int newFill, Optional<WorldClock> newUpdated) {
        return new JarContents(stage, newCulture, newClock, newFill, newUpdated, keeper);
    }

    public enum Stage implements StringRepresentable {
        WATER("water"), BATTER("batter"), STARTER("starter");

        public static final Codec<Stage> CODEC = StringRepresentable.fromEnum(Stage::values);
        public static final StreamCodec<ByteBuf, Stage> STREAM_CODEC = ByteBufCodecs.idMapper(
                ByIdMap.continuous(Stage::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Stage::ordinal);

        private final String name;

        Stage(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    /** What the jar looks like from the outside. */
    public enum Mood implements StringRepresentable {
        EMPTY("empty"), WATER("water"), BATTER("batter"), HAPPY("happy"), HUNGRY("hungry"), SOUR("sour"), ASLEEP("asleep");

        private final String name;

        Mood(String name) {
            this.name = name;
        }

        public boolean isStarter() {
            return ordinal() >= HAPPY.ordinal();
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
