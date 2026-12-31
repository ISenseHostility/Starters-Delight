package dev.startersdelight.block;

import dev.startersdelight.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;

/**
 * The opening of a Starter Jar for hoppers and droppers, made anew every time one looks. They bring one item at a time, so
 * a sour starter, which needs more at once, gets nothing from them. Nothing can be taken out.
 */
final class FlourSlot extends SimpleContainer implements WorldlyContainer {
    private static final int[] SLOTS = {0};

    private final LevelAccessor level;
    private final BlockPos pos;

    FlourSlot(LevelAccessor level, BlockPos pos) {
        super(1);
        this.level = level;
        this.pos = pos;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(ModTags.STARTER_FOOD) && getItem(slot).isEmpty()
                && level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar && jar.mealSize() == 1;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    /** The starter eats whatever arrives. */
    @Override
    public void setChanged() {
        ItemStack flour = getItem(0);
        if (!flour.isEmpty() && level instanceof ServerLevel server) StarterJarBlock.feed(server, pos, flour);
    }
}
