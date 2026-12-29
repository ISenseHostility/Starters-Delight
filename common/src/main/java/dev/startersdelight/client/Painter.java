package dev.startersdelight.client;

import dev.startersdelight.culture.ScorePattern;

/** Drawing on a screen, reduced to what this mod needs. */
public interface Painter {
    void fill(int left, int top, int right, int bottom, int color);

    default void outline(int x, int y, int width, int height, int color) {
        fill(x, y, x + width, y + 1, color);
        fill(x, y + height - 1, x + width, y + height, color);
        fill(x, y + 1, x + 1, y + height - 1, color);
        fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    int TOOLTIP_CELL = 3;
    int TOOLTIP_MARGIN = 3;
    int TOOLTIP_SIZE = TOOLTIP_CELL * ScorePattern.SIZE + 2 * TOOLTIP_MARGIN;

    /** The small picture of a pattern inside a tooltip. */
    default void pattern(long pattern, int x, int y) {
        fill(x, y, x + TOOLTIP_SIZE, y + TOOLTIP_SIZE, 0xFFB5793D);
        for (int row = 0; row < ScorePattern.SIZE; row++) {
            for (int column = 0; column < ScorePattern.SIZE; column++) {
                if (!ScorePattern.get(pattern, row, column)) continue;
                int left = x + TOOLTIP_MARGIN + column * TOOLTIP_CELL;
                int top = y + TOOLTIP_MARGIN + row * TOOLTIP_CELL;
                fill(left, top, left + TOOLTIP_CELL, top + TOOLTIP_CELL, 0xFFF7E3B5);
            }
        }
    }
}
