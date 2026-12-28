package dev.startersdelight.block;

import com.mojang.serialization.MapCodec;
import dev.startersdelight.client.ClientHooks;
import dev.startersdelight.item.StencilItem;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.tag.ModTags;

/** Dough that rises where it stands, and can be carved with a knife once it has. */
public class RawLoafBlock extends LoafBlock {
    public static final MapCodec<RawLoafBlock> CODEC = simpleCodec(RawLoafBlock::new);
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
        return state != null && context.getItemInHand().has(ModDataComponents.RISEN) ? state.setValue(RISE, FULLY_RISEN) : state;
    }

    /** Starts the clock right away, or a player who goes straight to bed would lose the night. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LoafBlockEntity loaf) loaf.settleRise();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof LoafBlockEntity loaf)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        if (stack.getItem() instanceof StencilItem) {
            if (!level.isClientSide) useStencil(stack, state, level, pos, player, loaf);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(ModTags.Items.KNIVES)) {
            boolean canCarve = isRisen(state) && !loaf.data().isScored();
            if (level.isClientSide && canCarve) {
                ClientHooks.openScoringScreen(pos);
            } else if (!level.isClientSide && !canCarve) {
                tell(player, isRisen(state) ? "message.startersdelight.already_scored" : "message.startersdelight.still_rising");
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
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
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LoafBlockEntity loaf) {
            loaf.settleRise();
            if (isRisen(level.getBlockState(pos))) {
                tell(player, loaf.data().isScored() ? "message.startersdelight.ready_to_bake" : "message.startersdelight.ready_to_score");
            } else {
                player.displayClientMessage(Component.translatable("message.startersdelight.rising", (int) (loaf.riseProgress() * 100)), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (isRisen(state)) stack.set(ModDataComponents.RISEN, Unit.INSTANCE);
        return stack;
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || isRisen(state) ? null : createTickerHelper(type, ModBlockEntities.LOAF.get(), LoafBlockEntity::serverTick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(RISE)];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RISE);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
