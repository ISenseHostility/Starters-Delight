package dev.startersdelight.block;

import dev.startersdelight.client.ClientProxy;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.item.StencilItem;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Dough that rises where it stands, and can be carved with a knife once it has. */
public class RawLoafBlock extends LoafBlock {
    public static final int FULLY_RISEN = 2;
    public static final IntegerProperty RISE = IntegerProperty.create("rise", 0, FULLY_RISEN);

    private static final VoxelShape[] SHAPES = {box(3, 0, 3, 13, 4, 13), box(3, 0, 3, 13, 6, 13), box(2, 0, 2, 14, 8, 14)};

    public RawLoafBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(RISE, 0));
    }

    public static boolean isRisen(BlockState state) {
        return state.getValue(RISE) == FULLY_RISEN;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state != null && ModItemData.RISEN.has(context.getItemInHand()) ? state.setValue(RISE, FULLY_RISEN) : state;
    }

    /** Starts the clock right away, or a player who goes straight to bed would lose the night. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof LoafBlockEntity loaf) loaf.settleRise();
    }

    @Override
    protected boolean useItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(level.getBlockEntity(pos) instanceof LoafBlockEntity loaf)) return false;

        if (stack.getItem() instanceof StencilItem) {
            if (!level.isClientSide()) useStencil(stack, state, level, pos, player, loaf);
            return true;
        }
        if (stack.is(ModTags.CARVING_TOOLS)) {
            boolean canCarve = isRisen(state) && !loaf.data().isScored();
            if (level.isClientSide() && canCarve) {
                ClientProxy.openScoringScreen(pos);
            } else if (!level.isClientSide() && !canCarve) {
                tell(player, isRisen(state) ? "message.startersdelight.already_scored" : "message.startersdelight.still_rising");
            }
            return true;
        }
        return false;
    }

    private static void useStencil(ItemStack stencil, BlockState state, Level level, BlockPos pos, Player player, LoafBlockEntity loaf) {
        long stored = StencilItem.pattern(stencil);
        if (loaf.data().isScored()) {
            StencilItem.copyFrom(stencil, loaf.data(), player);
        } else if (!isRisen(state)) {
            tell(player, "message.startersdelight.still_rising");
        } else if (stored == 0L) {
            tell(player, "message.startersdelight.stencil_blank");
        } else {
            score(level, pos, loaf, stored);
        }
    }

    /** Carves the loaf. Callers check that it is risen and not carved yet. */
    public static void score(Level level, BlockPos pos, LoafBlockEntity loaf, long pattern) {
        loaf.setData(loaf.data().withPattern(pattern));
        level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 0.6F, 1.4F);
    }

    @Override
    protected boolean useHand(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof LoafBlockEntity loaf) {
            loaf.settleRise();
            if (isRisen(level.getBlockState(pos))) {
                tell(player, loaf.data().isScored() ? "message.startersdelight.ready_to_bake" : "message.startersdelight.ready_to_score");
            } else {
                Mc.actionBar(player, Component.translatable("message.startersdelight.rising", (int) (loaf.riseProgress() * 100)));
            }
        }
        return true;
    }

    private static void tell(Player player, String key) {
        Mc.actionBar(player, Component.translatable(key));
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || isRisen(state) ? null : createTickerHelper(type, ModBlockEntities.LOAF.get(), LoafBlockEntity::serverTick);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(RISE)];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RISE);
    }

}
