package dev.startersdelight.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** A block with a {@link DataBlockEntity}. Turns the block methods of this Minecraft version into simpler ones. */
@SuppressWarnings("deprecation") // "Call these through the block state", but they are meant to be overridden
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
    public final InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean used = useItem(player.getItemInHand(hand), state, level, pos, player, hand)
                || (hand == InteractionHand.MAIN_HAND && useHand(state, level, pos, player));
        return used ? InteractionResult.sidedSuccess(level.isClientSide()) : InteractionResult.PASS;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof DataBlockEntity data) data.writeItem(stack);
        return stack;
    }

    @Override
    public final int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return comparatorSignal(state);
    }

    @Override
    public final boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return !blocksPaths() && super.isPathfindable(state, level, pos, type);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
