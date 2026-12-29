package dev.startersdelight.client;

import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.culture.ScorePattern;
import net.minecraft.world.level.block.state.BlockState;

/** Which pixels on top of a loaf are carved. */
public final class PatternPixels {
    public static final float PIXEL = 1.0F / 16.0F;
    public static final float TOP = 8 * PIXEL + 0.002F;
    /** The canvas covers pixels 4 to 12 of the block. */
    private static final int MAX = 12;

    private PatternPixels() {}

    public static boolean isBaked(BlockState state) {
        return state.getBlock() instanceof BakedLoafBlock;
    }

    /** Everything west of this pixel has been eaten. */
    public static int cutEdge(BlockState state) {
        return isBaked(state) ? BakedLoafBlock.cutEdge(state.getValue(BakedLoafBlock.EATEN)) : 0;
    }

    public static void forEach(long pattern, int cutEdge, Pixel pixel) {
        for (int row = 0; row < ScorePattern.SIZE; row++) {
            for (int column = 0; column < ScorePattern.SIZE; column++) {
                // The player looks south at a north-facing loaf: up is +z and left is +x.
                int x = MAX - 1 - column;
                int z = MAX - 1 - row;
                if (x >= cutEdge && ScorePattern.get(pattern, row, column)) pixel.draw(x, z);
            }
        }
    }

    /** Calls back with the corners of one pixel. The texture part is a little smaller to avoid bleeding. */
    public static void corners(int x, int z, Corner corner) {
        corner.add(x * PIXEL, z * PIXEL, (x + 0.1F) * PIXEL, (z + 0.1F) * PIXEL);
        corner.add(x * PIXEL, (z + 1) * PIXEL, (x + 0.1F) * PIXEL, (z + 0.9F) * PIXEL);
        corner.add((x + 1) * PIXEL, (z + 1) * PIXEL, (x + 0.9F) * PIXEL, (z + 0.9F) * PIXEL);
        corner.add((x + 1) * PIXEL, z * PIXEL, (x + 0.9F) * PIXEL, (z + 0.1F) * PIXEL);
    }

    public interface Pixel {
        void draw(int x, int z);
    }

    public interface Corner {
        void add(float x, float z, float u, float v);
    }
}
