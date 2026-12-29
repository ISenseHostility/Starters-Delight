package dev.startersdelight.client;

import dev.startersdelight.compat.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;

public class ScoringScreen extends PatternScreen {
    public ScoringScreen(BlockPos pos) {
        super(pos);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, titleTop(), 0xFFFFFFFF);
        // The canvas is 8 texture pixels wide, with one more on each side as a border.
        int size = GRID + 2 * BORDER;
        graphics.blit(RenderPipelines.GUI_TEXTURED, Mc.id(DOUGH), gridLeft() - BORDER, gridTop() - BORDER, 3, 3, size, size, 10, 10, 16, 16);
        paintCells(graphics::fill, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return draw(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return draw(event.x(), event.y(), event.button()) || super.mouseDragged(event, dragX, dragY);
    }
}
