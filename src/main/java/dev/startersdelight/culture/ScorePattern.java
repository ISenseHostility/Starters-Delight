package dev.startersdelight.culture;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** An 8x8 black-and-white picture stored in the 64 bits of a long. Row 0 is the top row. */
public final class ScorePattern {
    public static final int SIZE = 8;

    public static final StreamCodec<ByteBuf, Long> STREAM_CODEC = StreamCodec.of(ByteBuf::writeLong, ByteBuf::readLong);

    /** Ready-made patterns for players who do not want to draw. */
    public static final long[] PRESETS = {
            parse("...##...", "...##...", "...##...", "########", "########", "...##...", "...##...", "...##..."),
            parse(".......#", ".#....#.", "..#..#..", "#..##..#", ".#.##.#.", "..####..", "...##...", "...##..."),
            parse("...##...", ".##..##.", ".#....#.", "#..##..#", "#..##..#", ".#....#.", ".##..##.", "...##..."),
            parse(".##..##.", "########", "########", "########", ".######.", "..####..", "...##...", "........"),
    };

    private ScorePattern() {}

    public static boolean get(long pattern, int row, int column) {
        return (pattern >>> (row * SIZE + column) & 1L) != 0;
    }

    public static long set(long pattern, int row, int column, boolean carved) {
        long bit = 1L << (row * SIZE + column);
        return carved ? pattern | bit : pattern & ~bit;
    }

    public static long parse(String... rows) {
        long pattern = 0L;
        for (int row = 0; row < SIZE; row++) {
            for (int column = 0; column < SIZE; column++) {
                if (rows[row].charAt(column) == '#') pattern = set(pattern, row, column, true);
            }
        }
        return pattern;
    }
}
