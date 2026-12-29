package dev.startersdelight.block;

import dev.startersdelight.compat.Mc;
import dev.startersdelight.effect.StrainTraits;
import dev.startersdelight.item.StencilItem;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A finished loaf. Eat it slice by slice, or cut slices off with a knife. */
public class BakedLoafBlock extends LoafBlock {
    public static final int SLICES = 4;
    /** Slices already gone. They are taken from the player's right. */
    public static final IntegerProperty EATEN = IntegerProperty.create("eaten", 0, SLICES - 1);

    public BakedLoafBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EATEN, 0));
    }

    /** Model x coordinate, in pixels and for a north-facing loaf, where the remaining bread starts. */
    public static int cutEdge(int eaten) {
        return 2 + 3 * eaten;
    }

    @Override
    protected boolean useItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(level.getBlockEntity(pos) instanceof LoafBlockEntity loaf)) return false;

        if (stack.getItem() instanceof StencilItem) {
            if (!level.isClientSide()) StencilItem.copyFrom(stack, loaf.data(), player);
            return true;
        }
        if (stack.is(ModTags.CARVING_TOOLS)) {
            if (!level.isClientSide()) {
                ItemStack slice = new ItemStack(ModItems.SOURDOUGH_SLICE.get());
                loaf.writeItem(slice);
                takeSlice(state, level, pos, player);
                popResource(level, pos, slice);
                level.playSound(null, pos, Mc.sound("block.wool.break"), SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean useHand(BlockState state, Level level, BlockPos pos, Player player) {
        if (!player.canEat(false) || !(level.getBlockEntity(pos) instanceof LoafBlockEntity loaf)) return false;
        if (!level.isClientSide()) {
            player.getFoodData().eat(ModItems.SLICE_NUTRITION, ModItems.SLICE_SATURATION);
            StrainTraits.apply(player, loaf.data());
            takeSlice(state, level, pos, player);
            level.playSound(null, pos, Mc.sound("entity.generic.eat"), SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return true;
    }

    private static void takeSlice(BlockState state, Level level, BlockPos pos, Player player) {
        int eaten = state.getValue(EATEN) + 1;
        if (eaten < SLICES) level.setBlock(pos, state.setValue(EATEN, eaten), Block.UPDATE_ALL);
        else level.removeBlock(pos, false);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int edge = cutEdge(state.getValue(EATEN));
        return switch (state.getValue(FACING)) {
            case EAST -> box(2, 0, edge, 14, 8, 14);
            case SOUTH -> box(2, 0, 2, 16 - edge, 8, 14);
            case WEST -> box(2, 0, 2, 14, 8, 16 - edge);
            default -> box(edge, 0, 2, 14, 8, 14);
        };
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int comparatorSignal(BlockState state) {
        return (SLICES - state.getValue(EATEN)) * 2;
    }

    @Override
    protected boolean blocksPaths() {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(EATEN);
    }

}
