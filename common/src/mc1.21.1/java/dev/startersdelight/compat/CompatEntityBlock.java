package dev.startersdelight.compat;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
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
    protected final ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                    InteractionHand hand, BlockHitResult hit) {
        return useItem(stack, state, level, pos, player, hand)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide()) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected final InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return useHand(state, level, pos, player) ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof DataBlockEntity data) data.writeItem(stack);
        return stack;
    }

    @Override
    protected final int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return comparatorSignal(state);
    }

    @Override
    protected final boolean isPathfindable(BlockState state, PathComputationType type) {
        return !blocksPaths() && super.isPathfindable(state, type);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Only used to write reports about the block list, never to create blocks. */
    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }
}
