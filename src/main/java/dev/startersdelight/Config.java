package dev.startersdelight;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-world balance settings. Synced to clients, because tooltips need them too. */
public final class Config {
    public static final int TICKS_PER_DAY = 24000;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.DoubleValue CATCH_DAYS = BUILDER
            .comment("Days a jar of flour and water needs to catch wild yeast.")
            .defineInRange("catchDays", 2.0, 0.0, 1000.0);
    private static final ModConfigSpec.DoubleValue HUNGRY_AFTER_DAYS = BUILDER
            .comment("Days after a feeding until a starter gets hungry.")
            .defineInRange("hungryAfterDays", 3.0, 0.01, 1000.0);
    private static final ModConfigSpec.DoubleValue SOUR_AFTER_DAYS = BUILDER
            .comment("Days after a feeding until a starter turns sour. Sour starters stop ageing.")
            .defineInRange("sourAfterDays", 6.0, 0.02, 1000.0);
    private static final ModConfigSpec.DoubleValue RISE_DAYS = BUILDER
            .comment("Days a loaf needs to rise at normal temperature.")
            .defineInRange("riseDays", 0.5, 0.0, 1000.0);
    private static final ModConfigSpec.DoubleValue MUTATION_CHANCE = BUILDER
            .comment("Chance that merging two starters causes a mutation, if neither of them has one.")
            .defineInRange("mutationChance", 0.1, 0.0, 1.0);
    private static final ModConfigSpec.BooleanValue DOUGH_BLOBS = BUILDER
            .comment("Whether starters that stay sour for too long climb out of their jar.")
            .define("doughBlobs", true);
    private static final ModConfigSpec.DoubleValue ESCAPE_AFTER_DAYS = BUILDER
            .comment("Days after a feeding until a starter escapes.")
            .defineInRange("escapeAfterDays", 9.0, 0.03, 1000.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {}

    public static long catchTicks() {
        return ticks(CATCH_DAYS);
    }

    public static long hungryTicks() {
        return ticks(HUNGRY_AFTER_DAYS);
    }

    /** Never earlier than hungry, even if the config says otherwise. */
    public static long sourTicks() {
        return Math.max(ticks(SOUR_AFTER_DAYS), hungryTicks() + 1);
    }

    /** Never earlier than sour, so there is always a warning. */
    public static long escapeTicks() {
        return Math.max(ticks(ESCAPE_AFTER_DAYS), sourTicks() + 1);
    }

    public static boolean doughBlobs() {
        return get(DOUGH_BLOBS);
    }

    public static double mutationChance() {
        return get(MUTATION_CHANCE);
    }

    public static long riseTicks() {
        return ticks(RISE_DAYS);
    }

    private static long ticks(ModConfigSpec.DoubleValue days) {
        return Math.round(get(days) * TICKS_PER_DAY);
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }
}
