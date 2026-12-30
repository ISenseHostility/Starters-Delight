package dev.startersdelight;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Balance settings from {@code config/startersdelight-common.toml}. The server decides: its values are sent to every player who
 * joins, because tooltips and the action bar need them too.
 */
public final class Config {
    public static final int TICKS_PER_DAY = 24000;
    private static final Logger LOGGER = LoggerFactory.getLogger("Starter's Delight");
    private static final String FILE_NAME = "startersdelight-common.toml";

    private static final List<Option> OPTIONS = List.of(
            new Option("catchDays", 2.0, 0.0, 1000.0, "Days a jar of flour and water needs to catch wild yeast."),
            new Option("hungryAfterDays", 3.0, 0.01, 1000.0, "Days after a feeding until a starter gets hungry."),
            new Option("sourAfterDays", 6.0, 0.02, 1000.0, "Days after a feeding until a starter turns sour. Sour starters stop ageing."),
            new Option("riseDays", 0.5, 0.0, 1000.0, "Days a loaf needs to rise at normal temperature."),
            new Option("mutationChance", 0.1, 0.0, 1.0, "Chance that merging two starters causes a mutation, if neither of them has one."),
            new Option("escapeAfterDays", 9.0, 0.03, 1000.0, "Days after a feeding until a starter climbs out of its jar."));
    private static final String DOUGH_BLOBS = "doughBlobs";

    private static Values local = Values.DEFAULT;
    private static Values active = Values.DEFAULT;

    private record Option(String key, double fallback, double min, double max, String comment) {}

    /** The settings of one game or server. */
    public record Values(double catchDays, double hungryAfterDays, double sourAfterDays, double riseDays, double mutationChance,
                         double escapeAfterDays, boolean doughBlobs) {
        public static final Values DEFAULT = parse(Map.of());

        static Values parse(Map<String, String> entries) {
            double[] numbers = OPTIONS.stream().mapToDouble(option -> number(option, entries.get(option.key))).toArray();
            return new Values(numbers[0], numbers[1], numbers[2], numbers[3], numbers[4], numbers[5], doughBlobs(entries.get(DOUGH_BLOBS)));
        }

        private static boolean doughBlobs(String text) {
            if (text == null || text.equalsIgnoreCase("true")) return true;
            if (text.equalsIgnoreCase("false")) return false;
            LOGGER.warn("{}: {} must be true or false, but is \"{}\". Using true.", FILE_NAME, DOUGH_BLOBS, text);
            return true;
        }

        private static double number(Option option, String text) {
            if (text == null) return option.fallback;
            try {
                double value = Double.parseDouble(text);
                if (value >= option.min && value <= option.max) return value;
            } catch (NumberFormatException e) {
                // Handled below, together with numbers that are out of range.
            }
            LOGGER.warn("{}: {} must be a number from {} to {}, but is \"{}\". Using {}.", FILE_NAME, option.key, option.min, option.max, text, option.fallback);
            return option.fallback;
        }

        private double[] numbers() {
            return new double[] {catchDays, hungryAfterDays, sourAfterDays, riseDays, mutationChance, escapeAfterDays};
        }

        public void write(FriendlyByteBuf buffer) {
            for (double number : numbers()) buffer.writeDouble(number);
            buffer.writeBoolean(doughBlobs);
        }

        public static Values read(FriendlyByteBuf buffer) {
            return new Values(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                    buffer.readDouble(), buffer.readBoolean());
        }

        String toFile() {
            StringBuilder text = new StringBuilder("# Settings of Starter's Delight. Restart the game or the server after changing them.\n");
            double[] numbers = numbers();
            for (int i = 0; i < numbers.length; i++) {
                Option option = OPTIONS.get(i);
                text.append("\n# ").append(option.comment).append(" Default: ").append(option.fallback).append('\n')
                        .append(option.key).append(" = ").append(numbers[i]).append('\n');
            }
            return text.append("\n# Whether starters that stay sour for too long climb out of their jar. Default: true\n")
                    .append(DOUGH_BLOBS).append(" = ").append(doughBlobs).append('\n').toString();
        }
    }

    private Config() {}

    static void load(Path folder) {
        Path file = folder.resolve(FILE_NAME);
        try {
            Map<String, String> entries = new HashMap<>();
            if (Files.exists(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String[] parts = line.split("#", 2)[0].split("=", 2);
                    if (parts.length == 2) entries.put(parts[0].trim(), parts[1].trim());
                }
            }
            local = Values.parse(entries);
            // Settings from newer versions are added to old files. Complete files are left alone.
            if (entries.size() < OPTIONS.size() + 1) {
                Files.createDirectories(folder);
                Files.writeString(file, local.toFile(), StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            LOGGER.error("Could not read or write {}, using the defaults", file, e);
        }
        active = local;
    }

    /** What this game read from its own file. */
    public static Values local() {
        return local;
    }

    public static void use(Values values) {
        active = values;
    }

    public static long catchTicks() {
        return ticks(active.catchDays);
    }

    public static long hungryTicks() {
        return ticks(active.hungryAfterDays);
    }

    /** Never earlier than hungry, even if the config says otherwise. */
    public static long sourTicks() {
        return Math.max(ticks(active.sourAfterDays), hungryTicks() + 1);
    }

    /** Never earlier than sour, so there is always a warning. */
    public static long escapeTicks() {
        return Math.max(ticks(active.escapeAfterDays), sourTicks() + 1);
    }

    public static boolean doughBlobs() {
        return active.doughBlobs;
    }

    public static double mutationChance() {
        return active.mutationChance;
    }

    public static long riseTicks() {
        return ticks(active.riseDays);
    }

    private static long ticks(double days) {
        return Math.round(days * TICKS_PER_DAY);
    }
}
