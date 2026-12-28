package dev.startersdelight.culture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.startersdelight.Config;
import dev.startersdelight.culture.JarContents.Mood;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Optional;
import java.util.Random;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The rules of a starter's life. Config is not loaded here, so these use the default settings. */
class CultureRulesTest {
    private static final long DAY = Config.TICKS_PER_DAY;
    private static final WorldClock START = new WorldClock(50_000, 80_000);

    private static WorldClock after(long ticks) {
        return START.minus(-ticks);
    }

    private static JarContents starter(int days) {
        return JarContents.starter(Culture.of(Strain.MEADOW, days), Optional.of(START));
    }

    @Test
    void sleepingAndFrozenDaylightBothCountAsTime() {
        assertEquals(12_000, START.ticksUntil(new WorldClock(62_000, 80_100)), "players slept");
        assertEquals(500, START.ticksUntil(new WorldClock(50_000, 80_500)), "daylight cycle is off");
        assertEquals(20, START.ticksUntil(new WorldClock(1_000, 80_020)), "/time set went backwards");
        assertEquals(0, START.ticksUntil(new WorldClock(0, 0)));
    }

    @Test
    void batterIsReadyAfterTheConfiguredTime() {
        JarContents batter = JarContents.batter(START, "Alex");
        assertFalse(batter.advance(after(Config.catchTicks() - 1), false).readyToCatch());
        JarContents done = batter.advance(after(Config.catchTicks()), false);
        assertTrue(done.readyToCatch());

        Culture caught = done.caught(Strain.BOG, Optional.empty()).culture().orElseThrow();
        assertEquals("Alex", caught.caughtBy());
        assertEquals(0, caught.ageTicks());
    }

    @Test
    void carryingBatterAroundDoesNotFermentIt() {
        JarContents carried = JarContents.batter(START, "Alex").advance(after(DAY), false).forCarrying();
        assertEquals(0, carried.advance(after(50 * DAY), false).clock());
    }

    @Test
    void moodFollowsTheLastFeeding() {
        JarContents starter = starter(0);
        assertEquals(Mood.HAPPY, starter.advance(after(Config.hungryTicks() - 1), false).mood(false));
        assertEquals(Mood.HUNGRY, starter.advance(after(Config.hungryTicks()), false).mood(false));
        assertEquals(Mood.SOUR, starter.advance(after(Config.sourTicks()), false).mood(false));
        assertEquals(Mood.HAPPY, starter.advance(after(Config.sourTicks()), false).fed().mood(false));
    }

    @Test
    void ageStopsWhenSour() {
        JarContents neglected = starter(0).advance(after(500 * DAY), false);
        assertEquals(Config.sourTicks(), neglected.culture().orElseThrow().ageTicks());
        assertEquals(Config.sourTicks(), neglected.advance(after(900 * DAY), false).culture().orElseThrow().ageTicks());
    }

    /** Unloaded chunks catch up in one big step, loaded ones in many small steps. Both must agree. */
    @Test
    void oneBigStepEqualsManySmallSteps() {
        Random random = new Random(1);
        JarContents small = starter(3);
        long time = 0;
        while (time < 8 * DAY) {
            time = Math.min(8 * DAY, time + random.nextInt(4000));
            small = small.advance(after(time), false);
        }
        assertEquals(starter(3).advance(after(8 * DAY), false), small);
    }

    @Test
    void iceStopsTimeCompletely() {
        JarContents rested = starter(10).advance(after(300 * DAY), true);
        assertEquals(10, rested.culture().orElseThrow().days());
        assertEquals(Mood.ASLEEP, rested.mood(true));
        assertEquals(Mood.HAPPY, rested.mood(false));
        assertEquals(Mood.SOUR, starter(0).advance(after(9 * DAY), false).mood(true), "ice cannot hide a sour starter");
    }

    @Test
    void feedingAndScoopingStayInRange() {
        JarContents jar = starter(0);
        for (int i = 0; i < 10; i++) jar = jar.fed();
        assertEquals(JarContents.MAX_FILL, jar.fill());
        for (int i = 0; i < 10; i++) jar = jar.scooped();
        assertEquals(1, jar.fill());
    }

    @Test
    void maturitySteps() {
        assertEquals(Maturity.YOUNG, Maturity.ofDays(6));
        assertEquals(Maturity.MATURE, Maturity.ofDays(7));
        assertEquals(Maturity.OLD, Maturity.ofDays(30));
        assertEquals(Maturity.OLD, Maturity.ofDays(99));
        assertEquals(Maturity.HEIRLOOM, Maturity.ofDays(100));
    }

    @Test
    void scoopsFromTheSameDayAreIdentical() {
        Culture morning = Culture.of(Strain.EMBER, 8).withAge(8 * DAY + 10);
        Culture evening = morning.withAge(8 * DAY + 20_000);
        assertNotEquals(morning, evening);
        assertEquals(morning.forSharing(), evening.forSharing());
    }

    @Test
    void patternsUseEveryBit() {
        long pattern = 0;
        for (int row = 0; row < 8; row++) for (int column = 0; column < 8; column++) {
            assertFalse(ScorePattern.get(pattern, row, column));
            pattern = ScorePattern.set(pattern, row, column, true);
            assertTrue(ScorePattern.get(pattern, row, column));
        }
        assertEquals(-1L, pattern);
        assertEquals(0L, ScorePattern.set(1L << 63, 7, 7, false));
        for (long preset : ScorePattern.PRESETS) assertNotEquals(0L, preset);
    }

    @Test
    void dataSurvivesDiskAndNetwork() {
        Culture culture = new Culture(Strain.FROST, 123_456, "Büßer 🍞", "Alex", Optional.of(ResourceLocation.withDefaultNamespace("grove")));
        roundTrip(Culture.CODEC, Culture.STREAM_CODEC, culture);
        roundTrip(LoafData.CODEC, LoafData.STREAM_CODEC, new LoafData(Strain.EMBER, Maturity.HEIRLOOM, "Cinder", Long.MIN_VALUE | 1));
        roundTrip(LoafData.CODEC, LoafData.STREAM_CODEC, LoafData.DEFAULT);
        roundTrip(JarContents.CODEC, JarContents.STREAM_CODEC, JarContents.water());
        roundTrip(JarContents.CODEC, JarContents.STREAM_CODEC, JarContents.batter(START, "Alex"));
        roundTrip(JarContents.CODEC, JarContents.STREAM_CODEC, JarContents.starter(culture, Optional.of(START)).fed());
    }

    private static <T> void roundTrip(Codec<T> codec, StreamCodec<ByteBuf, T> streamCodec, T value) {
        assertEquals(value, codec.parse(JsonOps.INSTANCE, codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow()).getOrThrow());
        ByteBuf buffer = Unpooled.buffer();
        streamCodec.encode(buffer, value);
        assertEquals(value, streamCodec.decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }
}
