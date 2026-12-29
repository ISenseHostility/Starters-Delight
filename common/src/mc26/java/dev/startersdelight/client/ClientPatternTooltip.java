package dev.startersdelight.client;

import dev.startersdelight.item.PatternTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

public record ClientPatternTooltip(PatternTooltip tooltip) implements ClientTooltipComponent {
    @Override
    public int getHeight(Font font) {
        return Painter.TOOLTIP_SIZE + 2;
    }

    @Override
    public int getWidth(Font font) {
        return Painter.TOOLTIP_SIZE;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        Painter painter = graphics::fill;
        painter.pattern(tooltip.pattern(), x, y);
    }
}
