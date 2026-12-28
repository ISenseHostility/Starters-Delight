package dev.startersdelight.client;

import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.item.PatternTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

public record ClientPatternTooltip(PatternTooltip tooltip) implements ClientTooltipComponent {
    private static final int CELL = 3;
    private static final int MARGIN = 3;
    private static final int SIZE = CELL * ScorePattern.SIZE + 2 * MARGIN;

    @Override
    public int getHeight() {
        return SIZE + 2;
    }

    @Override
    public int getWidth(Font font) {
        return SIZE;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        graphics.fill(x, y, x + SIZE, y + SIZE, 0xFFB5793D);
        for (int row = 0; row < ScorePattern.SIZE; row++) {
            for (int column = 0; column < ScorePattern.SIZE; column++) {
                if (!ScorePattern.get(tooltip.pattern(), row, column)) continue;
                int left = x + MARGIN + column * CELL;
                int top = y + MARGIN + row * CELL;
                graphics.fill(left, top, left + CELL, top + CELL, 0xFFF7E3B5);
            }
        }
    }
}
