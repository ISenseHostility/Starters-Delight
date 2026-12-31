package dev.startersdelight.culture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import dev.startersdelight.Config;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.Lineage.Parent;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.RandomSource;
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
        assertEquals("Alex", caught.lineage().caughtBy());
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
    void mealsDependOnTheMood() {
        JarContents starter = starter(0);
        assertEquals(1, starter.mealSize(false), "there is room for more");
        assertEquals(0, starter.withFill(JarContents.MAX_FILL).mealSize(false), "full and happy");
        JarContents hungry = starter.withFill(JarContents.MAX_FILL).advance(after(Config.hungryTicks()), false);
        assertEquals(1, hungry.mealSize(false));
        assertEquals(0, hungry.mealSize(true), "full and asleep");
        JarContents sour = starter.advance(after(Config.sourTicks()), false);
        assertEquals(JarContents.SOUR_RESCUE_FLOUR, sour.mealSize(false));
        assertEquals(JarContents.SOUR_RESCUE_FLOUR, sour.mealSize(true));
        assertEquals(0, JarContents.water().mealSize(false));
        assertEquals(0, JarContents.batter(START, "Alex").mealSize(false));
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
        Culture culture = new Culture(new Genes(Strain.FROST, Optional.of(Strain.EMBER), Optional.of(Mutation.LIVELY)), 123_456, "Büßer 🍞",
                new Lineage("Alex", Optional.of("minecraft:grove"), "Steve",
                        List.of(new Parent("Mum", Strain.FROST), new Parent("", Strain.EMBER))));
        roundTrip(LoafData.CODEC, culture.toLoaf());
        roundTrip(Culture.CODEC, culture);
        roundTrip(LoafData.CODEC, LoafData.of(Strain.EMBER, Maturity.HEIRLOOM, "Cinder", Long.MIN_VALUE | 1));
        roundTrip(LoafData.CODEC, LoafData.DEFAULT);
        roundTrip(JarContents.CODEC, JarContents.water());
        roundTrip(JarContents.CODEC, JarContents.batter(START, "Alex"));
        roundTrip(JarContents.CODEC, JarContents.starter(culture, Optional.of(START)).fed());
    }

    /** Worlds made with version 0.1.0 have no second strain, mutation, parents or gifts. */
    @Test
    void oldSavesStillLoad() {
        var jar = JsonParser.parseString("""
                {"stage": "starter", "clock": 40, "fill": 3, "updated": {"day_time": 1, "game_time": 2}, "culture":
                {"strain": "bog", "age": 48000, "name": "Swampy", "caught_by": "Alex", "origin": "minecraft:swamp"}}""");
        Culture culture = JarContents.CODEC.parse(JsonOps.INSTANCE, jar).result().orElseThrow().culture().orElseThrow();
        assertEquals(Genes.of(Strain.BOG), culture.genes());
        assertEquals(Lineage.caught("Alex", Optional.of("minecraft:swamp")), culture.lineage());
        assertEquals("Swampy", culture.name());
        assertEquals(2, culture.days());

        var loaf = JsonParser.parseString("{\"strain\": \"ember\", \"maturity\": \"old\", \"starter_name\": \"Cinder\", \"pattern\": 5}");
        assertEquals(LoafData.of(Strain.EMBER, Maturity.OLD, "Cinder", 5L), LoafData.CODEC.parse(JsonOps.INSTANCE, loaf).result().orElseThrow());
    }

    @Test
    void aStarterWithoutCultureIsRejected() {
        assertTrue(JarContents.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"stage\": \"starter\"}")).result().isEmpty());
    }

    @Test
    void mergingKeepsTheMainStrainAndAddsTheOther() {
        Culture bubbles = Culture.of(Strain.MEADOW, 100).withName("Bubbles");
        Culture frosty = Culture.of(Strain.FROST, 20).withName("Frosty");
        Culture child = bubbles.mergedWith(frosty, RandomSource.create(1), 0).orElseThrow();
        assertEquals(new Genes(Strain.MEADOW, Optional.of(Strain.FROST), Optional.empty()), child.genes());
        assertEquals("Bubbles", child.name());
        assertEquals(60, child.days());
        assertEquals(List.of(new Parent("Bubbles", Strain.MEADOW), new Parent("Frosty", Strain.FROST)), child.lineage().parents());

        // A third starter replaces the second strain, and a scoop of a child brings its other strain.
        assertEquals(Optional.of(Strain.BOG), child.mergedWith(Culture.of(Strain.BOG, 0), RandomSource.create(1), 0).orElseThrow().genes().second());
        assertEquals(Optional.of(Strain.FROST), bubbles.mergedWith(child, RandomSource.create(1), 0).orElseThrow().genes().second());
    }

    @Test
    void mergingTheSameStrainDoesNothing() {
        Culture meadow = Culture.of(Strain.MEADOW, 5);
        assertTrue(meadow.mergedWith(Culture.of(Strain.MEADOW, 50), RandomSource.create(1), 1).isEmpty());
        Culture mixed = meadow.mergedWith(Culture.of(Strain.EMBER, 5), RandomSource.create(1), 0).orElseThrow();
        assertTrue(mixed.mergedWith(Culture.of(Strain.EMBER, 5), RandomSource.create(1), 1).isEmpty(), "no rerolling with the same scoop");
    }

    @Test
    void mutationsAppearAndAreInherited() {
        Culture meadow = Culture.of(Strain.MEADOW, 5);
        Culture bog = Culture.of(Strain.BOG, 5);
        assertTrue(meadow.mergedWith(bog, RandomSource.create(1), 1).orElseThrow().genes().mutation().isPresent());

        Culture potentBog = bog.withGenes(bog.genes().withMutation(Mutation.POTENT));
        Culture hardyMeadow = meadow.withGenes(meadow.genes().withMutation(Mutation.HARDY));
        assertEquals(Optional.of(Mutation.POTENT), meadow.mergedWith(potentBog, RandomSource.create(1), 0).orElseThrow().genes().mutation());
        assertEquals(Optional.of(Mutation.HARDY), hardyMeadow.mergedWith(potentBog, RandomSource.create(1), 0).orElseThrow().genes().mutation());
        // The same strain can still pass on a mutation.
        assertEquals(Optional.of(Mutation.HARDY), meadow.mergedWith(hardyMeadow, RandomSource.create(1), 0).orElseThrow().genes().mutation());
    }

    @Test
    void mutationChanceIsAboutRight() {
        RandomSource random = RandomSource.create(7);
        int mutations = 0;
        for (int i = 0; i < 10_000; i++) {
            if (Culture.of(Strain.MEADOW, 0).mergedWith(Culture.of(Strain.BOG, 0), random, 0.1).orElseThrow().genes().mutation().isPresent()) mutations++;
        }
        assertEquals(1000, mutations, 150);
    }

    @Test
    void genesChangeRisingAndPatience() {
        Genes meadow = Genes.of(Strain.MEADOW);
        Genes mixed = new Genes(Strain.MEADOW, Optional.of(Strain.EMBER), Optional.empty());
        assertTrue(mixed.riseSpeed() > meadow.riseSpeed() && mixed.riseSpeed() < Genes.of(Strain.EMBER).riseSpeed());
        assertEquals(2 * meadow.riseSpeed(), meadow.withMutation(Mutation.LIVELY).riseSpeed());

        Culture hardy = Culture.of(Strain.MEADOW, 0).withGenes(meadow.withMutation(Mutation.HARDY));
        JarContents jar = JarContents.starter(hardy, Optional.of(START));
        assertEquals(Mood.HAPPY, jar.advance(after(2 * Config.hungryTicks() - 1), false).mood(false));
        assertEquals(Mood.HUNGRY, jar.advance(after(2 * Config.hungryTicks()), false).mood(false));
        assertEquals(Mood.SOUR, jar.advance(after(2 * Config.sourTicks()), false).mood(false));
    }

    @Test
    void neglectedStartersEscapeAfterAWarning() {
        assertFalse(starter(0).advance(after(Config.sourTicks()), false).wantsToEscape(), "it turns sour first");
        assertFalse(starter(0).advance(after(Config.escapeTicks() - 1), false).wantsToEscape());
        assertTrue(starter(0).advance(after(Config.escapeTicks()), false).wantsToEscape());
        assertFalse(starter(0).advance(after(Config.escapeTicks()), false).fed().wantsToEscape());
        assertFalse(starter(0).advance(after(500 * DAY), true).wantsToEscape(), "ice keeps it asleep");
        assertFalse(JarContents.batter(START, "Alex").advance(after(500 * DAY), false).wantsToEscape());
    }

    private static <T> void roundTrip(Codec<T> codec, T value) {
        roundTrip(codec, JsonOps.INSTANCE, value);
        roundTrip(codec, NbtOps.INSTANCE, value);
    }

    private static <T, D> void roundTrip(Codec<T> codec, DynamicOps<D> format, T value) {
        D written = codec.encodeStart(format, value).result().orElseThrow();
        assertEquals(value, codec.parse(format, written).result().orElseThrow());
    }
}
