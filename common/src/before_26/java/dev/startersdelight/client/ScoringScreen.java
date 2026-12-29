package dev.startersdelight.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.startersdelight.compat.Mc;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;

public class ScoringScreen extends PatternScreen {
    public ScoringScreen(BlockPos pos) {
        super(pos);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Drawing.screenBackground(this, graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, titleTop(), 0xFFFFFFFF);
        // The canvas is 8 texture pixels wide, with one more on each side as a border.
        RenderSystem.enableBlend();
        int size = GRID + 2 * BORDER;
        graphics.blit(Mc.id(DOUGH), gridLeft() - BORDER, gridTop() - BORDER, size, size, 3, 3, 10, 10, 16, 16);
        paintCells(graphics::fill, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return draw(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return draw(mouseX, mouseY, button) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }
}
