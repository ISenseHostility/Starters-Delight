package dev.startersdelight.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.network.ScoreLoafPayload;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** An 8x8 canvas on top of the loaf. Left button carves, right button smooths over. */
public class ScoringScreen extends Screen {
    private static final ResourceLocation DOUGH = StartersDelight.id("textures/block/raw_loaf_top.png");
    private static final int CELL = 14;
    private static final int GRID = CELL * ScorePattern.SIZE;
    private static final int BORDER = CELL;
    private static final int TITLE_HEIGHT = 14;
    private static final int BUTTONS_HEIGHT = 50;
    private static final int BUTTON_WIDTH = 82;
    private static final int GAP = 4;

    private final BlockPos pos;
    private long pattern;
    private int nextPreset;
    private boolean mirror;
    private Button doneButton;

    public ScoringScreen(BlockPos pos) {
        super(Component.translatable("screen.startersdelight.scoring"));
        this.pos = pos;
    }

    private int gridLeft() {
        return (width - GRID) / 2;
    }

    private int gridTop() {
        int total = TITLE_HEIGHT + GRID + 2 * BORDER + BUTTONS_HEIGHT;
        return (height - total) / 2 + TITLE_HEIGHT + BORDER;
    }

    @Override
    protected void init() {
        int left = width / 2 - BUTTON_WIDTH - GAP / 2;
        int right = width / 2 + GAP / 2;
        int top = gridTop() + GRID + BORDER + 6;
        addRenderableWidget(CycleButton.onOffBuilder(mirror)
                .create(left, top, BUTTON_WIDTH, 20, Component.translatable("screen.startersdelight.mirror"), (button, value) -> mirror = value));
        addRenderableWidget(Button.builder(Component.translatable("screen.startersdelight.preset"), button -> {
            pattern = ScorePattern.PRESETS[nextPreset];
            nextPreset = (nextPreset + 1) % ScorePattern.PRESETS.length;
        }).bounds(right, top, BUTTON_WIDTH, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.startersdelight.clear"), button -> pattern = 0L)
                .bounds(left, top + 24, BUTTON_WIDTH, 20).build());
        doneButton = addRenderableWidget(Button.builder(Component.translatable("screen.startersdelight.carve"), button -> carve())
                .bounds(right, top + 24, BUTTON_WIDTH, 20).build());
    }

    private void carve() {
        PacketDistributor.sendToServer(new ScoreLoafPayload(pos, pattern));
        onClose();
    }

    @Override
    public void tick() {
        if (minecraft.level == null || !(minecraft.level.getBlockEntity(pos) instanceof LoafBlockEntity)
                || !minecraft.player.canInteractWithBlock(pos, 1.0)) {
            onClose();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        doneButton.active = pattern != 0L;
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = gridLeft();
        int top = gridTop();
        graphics.drawCenteredString(font, title, width / 2, top - BORDER - TITLE_HEIGHT + 2, 0xFFFFFF);

        // The canvas is 8 texture pixels wide, with one more on each side as a border.
        RenderSystem.enableBlend();
        int size = GRID + 2 * BORDER;
        graphics.blit(DOUGH, left - BORDER, top - BORDER, size, size, 3, 3, 10, 10, 16, 16);

        for (int row = 0; row < ScorePattern.SIZE; row++) {
            for (int column = 0; column < ScorePattern.SIZE; column++) {
                int x = left + column * CELL;
                int y = top + row * CELL;
                if (ScorePattern.get(pattern, row, column)) {
                    graphics.fill(x, y, x + CELL, y + CELL, 0xFF9C7143);
                    graphics.fill(x, y, x + CELL, y + 2, 0xFF7A5530);
                }
                graphics.renderOutline(x, y, CELL + 1, CELL + 1, 0x30604020);
            }
        }
        int hovered = cellAt(mouseX, mouseY);
        if (hovered >= 0) {
            int x = left + hovered % ScorePattern.SIZE * CELL;
            int y = top + hovered / ScorePattern.SIZE * CELL;
            graphics.renderOutline(x, y, CELL + 1, CELL + 1, 0xFF604020);
        }
    }

    /** Index of the cell under the mouse, or -1. */
    private int cellAt(double mouseX, double mouseY) {
        double column = (mouseX - gridLeft()) / CELL;
        double row = (mouseY - gridTop()) / CELL;
        if (column < 0 || row < 0 || column >= ScorePattern.SIZE || row >= ScorePattern.SIZE) return -1;
        return (int) row * ScorePattern.SIZE + (int) column;
    }

    private boolean draw(double mouseX, double mouseY, int button) {
        int cell = cellAt(mouseX, mouseY);
        if (cell < 0 || button > 1) return false;
        int row = cell / ScorePattern.SIZE;
        int column = cell % ScorePattern.SIZE;
        pattern = ScorePattern.set(pattern, row, column, button == 0);
        if (mirror) pattern = ScorePattern.set(pattern, row, ScorePattern.SIZE - 1 - column, button == 0);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return draw(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return draw(mouseX, mouseY, button) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
