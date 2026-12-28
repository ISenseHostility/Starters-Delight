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

    public static long riseTicks() {
        return ticks(RISE_DAYS);
    }

    private static long ticks(ModConfigSpec.DoubleValue days) {
        double value = SPEC.isLoaded() ? days.get() : days.getDefault();
        return Math.round(value * TICKS_PER_DAY);
    }
}
