package dev.startersdelight.client;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.network.ScoreLoaf;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * An 8x8 canvas on top of the loaf. Left button carves, right button smooths over. How a screen gets its picture and its
 * mouse clicks differs between Minecraft versions, so that part is in ScoringScreen.
 */
public abstract class PatternScreen extends Screen {
    protected static final String DOUGH = "textures/block/raw_loaf_top.png";
    protected static final int CELL = 14;
    protected static final int GRID = CELL * ScorePattern.SIZE;
    protected static final int BORDER = CELL;
    private static final int TITLE_HEIGHT = 14;
    private static final int BUTTONS_HEIGHT = 50;
    private static final int BUTTON_WIDTH = 82;
    private static final int GAP = 4;

    private final BlockPos pos;
    private long pattern;
    private int nextPreset;
    private boolean mirror;
    private Button doneButton;

    protected PatternScreen(BlockPos pos) {
        super(Component.translatable("screen.startersdelight.scoring"));
        this.pos = pos;
    }

    protected int gridLeft() {
        return (width - GRID) / 2;
    }

    protected int gridTop() {
        int total = TITLE_HEIGHT + GRID + 2 * BORDER + BUTTONS_HEIGHT;
        return (height - total) / 2 + TITLE_HEIGHT + BORDER;
    }

    protected int titleTop() {
        return gridTop() - BORDER - TITLE_HEIGHT + 2;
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
        StartersDelight.platform().sendToServer(new ScoreLoaf(pos, pattern));
        onClose();
    }

    @Override
    public void tick() {
        doneButton.active = pattern != 0L;
        if (minecraft.level == null || !(minecraft.level.getBlockEntity(pos) instanceof LoafBlockEntity) || !Mc.canReach(minecraft.player, pos)) {
            onClose();
        }
    }

    protected void paintCells(Painter painter, int mouseX, int mouseY) {
        for (int cell = 0; cell < ScorePattern.SIZE * ScorePattern.SIZE; cell++) {
            int x = cellLeft(cell);
            int y = cellTop(cell);
            if (ScorePattern.get(pattern, cell / ScorePattern.SIZE, cell % ScorePattern.SIZE)) {
                painter.fill(x, y, x + CELL, y + CELL, 0xFF9C7143);
                painter.fill(x, y, x + CELL, y + 2, 0xFF7A5530);
            }
            painter.outline(x, y, CELL + 1, CELL + 1, 0x30604020);
        }
        int hovered = cellAt(mouseX, mouseY);
        if (hovered >= 0) painter.outline(cellLeft(hovered), cellTop(hovered), CELL + 1, CELL + 1, 0xFF604020);
    }

    private int cellLeft(int cell) {
        return gridLeft() + cell % ScorePattern.SIZE * CELL;
    }

    private int cellTop(int cell) {
        return gridTop() + cell / ScorePattern.SIZE * CELL;
    }

    /** Index of the cell under the mouse, or -1. */
    private int cellAt(double mouseX, double mouseY) {
        double column = (mouseX - gridLeft()) / CELL;
        double row = (mouseY - gridTop()) / CELL;
        if (column < 0 || row < 0 || column >= ScorePattern.SIZE || row >= ScorePattern.SIZE) return -1;
        return (int) row * ScorePattern.SIZE + (int) column;
    }

    protected boolean draw(double mouseX, double mouseY, int button) {
        int cell = cellAt(mouseX, mouseY);
        if (cell < 0 || button > 1) return false;
        int row = cell / ScorePattern.SIZE;
        int column = cell % ScorePattern.SIZE;
        pattern = ScorePattern.set(pattern, row, column, button == 0);
        if (mirror) pattern = ScorePattern.set(pattern, row, ScorePattern.SIZE - 1 - column, button == 0);
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
