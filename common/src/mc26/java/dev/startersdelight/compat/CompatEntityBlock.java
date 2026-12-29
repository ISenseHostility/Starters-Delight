package dev.startersdelight.compat;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** A block with a {@link DataBlockEntity}. Turns the block methods of this Minecraft version into simpler ones. */
public abstract class CompatEntityBlock extends BaseEntityBlock {
    protected CompatEntityBlock(Properties properties) {
        super(properties);
    }

    /** What an item does to this block. Returns false if it does nothing special. */
    protected boolean useItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        return false;
    }

    /** What happens when a player uses this block and the item in their hand has nothing to do with it. */
    protected boolean useHand(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    protected int comparatorSignal(BlockState state) {
        return 0;
    }

    /** Whether mobs should always walk around this block. */
    protected boolean blocksPaths() {
        return false;
    }

    /** Both sides read the item, so a placed block looks right at once instead of after the first update. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof DataBlockEntity data) data.readItem(stack);
    }

    @Override
    protected final InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                InteractionHand hand, BlockHitResult hit) {
        return useItem(stack, state, level, pos, player, hand) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected final InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return useHand(state, level, pos, player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
                                     BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        ItemStack stack = super.getCloneItemStack(level, pos, state, includeData);
        if (level.getBlockEntity(pos) instanceof DataBlockEntity data) data.writeItem(stack);
        return stack;
    }

    @Override
    protected final int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return comparatorSignal(state);
    }

    @Override
    protected final boolean isPathfindable(BlockState state, PathComputationType type) {
        return !blocksPaths() && super.isPathfindable(state, type);
    }

    /** Asked for by Minecraft 26.1 and gone in 26.4. Only used to write reports about the block list, never to create blocks. */
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }
}
