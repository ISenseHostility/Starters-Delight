package dev.startersdelight.block;

import com.mojang.serialization.MapCodec;
import dev.startersdelight.Config;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModTagKeys;
import dev.startersdelight.registry.ModTriggers;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Water, then flour, then patience: the home of a starter. */
public class StarterJarBlock extends BaseEntityBlock {
    public static final MapCodec<StarterJarBlock> CODEC = simpleCodec(StarterJarBlock::new);
    public static final EnumProperty<Mood> MOOD = EnumProperty.create("mood", Mood.class);
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 1, JarContents.MAX_FILL);

    private static final VoxelShape SHAPE = box(4, 0, 4, 12, 13, 12);

    public StarterJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MOOD, Mood.EMPTY).setValue(FILL, 1));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        boolean handled = isWater(stack) || stack.is(ModTagKeys.STARTER_FOOD) || stack.is(ModItems.STARTER_BOWL.get())
                || stack.is(Items.BOWL) || (stack.is(Items.NAME_TAG) && stack.has(DataComponents.CUSTOM_NAME));
        if (!handled) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        // The server decides what happens, so client and server can never disagree about the state of the starter.
        if (!level.isClientSide) useOnServer(stack, level, pos, player, hand, jar);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void useOnServer(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand, StarterJarBlockEntity jar) {
        jar.settle();
        JarContents contents = jar.contents();
        Mood mood = jar.mood();

        if (isWater(stack)) {
            if (contents != null) {
                tell(player, "message.startersdelight.jar_in_use");
                return;
            }
            ItemStack emptied = new ItemStack(stack.is(Items.WATER_BUCKET) ? Items.BUCKET : Items.GLASS_BOTTLE);
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, emptied));
            jar.setContents(JarContents.water());
            play(level, pos, SoundEvents.BOTTLE_EMPTY);
        } else if (stack.is(ModTagKeys.STARTER_FOOD)) {
            addFlour(stack, level, pos, player, jar, contents, mood);
        } else if (stack.is(ModItems.STARTER_BOWL.get())) {
            Culture scoop = stack.get(ModDataComponents.CULTURE);
            if (scoop == null || (mood != Mood.BATTER && !mood.isStarter())) {
                tell(player, "message.startersdelight.needs_batter");
            } else if (mood == Mood.BATTER) {
                String giver = stack.getOrDefault(ModDataComponents.SCOOPED_BY, "");
                boolean gift = !giver.isEmpty() && !giver.equals(player.getGameProfile().getName());
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BOWL)));
                jar.setContents(JarContents.starter(gift ? scoop.withGiftFrom(giver) : scoop, Optional.of(WorldClock.now(level))));
                play(level, pos, SoundEvents.HONEY_BLOCK_PLACE);
            } else {
                merge(stack, (ServerLevel) level, pos, player, hand, jar, contents, mood, scoop);
            }
        } else if (stack.is(Items.BOWL)) {
            takeScoop(stack, level, pos, player, hand, jar, contents, mood);
        } else if (stack.is(Items.NAME_TAG)) {
            if (!mood.isStarter()) {
                tell(player, "message.startersdelight.nothing_to_name");
                return;
            }
            jar.setContents(contents.renamed(stack.getHoverName().getString()));
            stack.consume(1, player);
            play(level, pos, SoundEvents.VILLAGER_WORK_CARTOGRAPHER);
        }
    }

    private static void addFlour(ItemStack stack, Level level, BlockPos pos, Player player, StarterJarBlockEntity jar,
                                 @Nullable JarContents contents, Mood mood) {
        int flour = 1;
        JarContents next;
        switch (mood) {
            case EMPTY -> {
                tell(player, "message.startersdelight.needs_water");
                return;
            }
            case BATTER -> {
                tell(player, "message.startersdelight.already_batter");
                return;
            }
            case WATER -> next = JarContents.batter(WorldClock.now(level), player.getGameProfile().getName());
            case SOUR -> {
                flour = JarContents.SOUR_RESCUE_FLOUR;
                if (stack.getCount() < flour && !player.hasInfiniteMaterials()) {
                    tell(player, "message.startersdelight.rescue", jar.displayName(), flour);
                    return;
                }
                next = contents.fed();
            }
            default -> {
                if (mood != Mood.HUNGRY && contents.fill() == JarContents.MAX_FILL) {
                    tell(player, "message.startersdelight.full", jar.displayName());
                    return;
                }
                next = contents.fed();
            }
        }
        stack.consume(flour, player);
        jar.setContents(next);
        play(level, pos, SoundEvents.HONEY_BLOCK_PLACE);
    }

    private static void merge(ItemStack stack, ServerLevel level, BlockPos pos, Player player, InteractionHand hand,
                              StarterJarBlockEntity jar, JarContents contents, Mood mood, Culture scoop) {
        Culture current = contents.culture().orElseThrow();
        if (mood == Mood.HUNGRY || mood == Mood.SOUR) {
            tell(player, "message.startersdelight.too_hungry_to_merge", jar.displayName());
            return;
        }
        if (contents.fill() == JarContents.MAX_FILL) {
            tell(player, "message.startersdelight.full", jar.displayName());
            return;
        }
        Culture result = current.mergedWith(scoop, level.random, Config.mutationChance()).orElse(null);
        if (result == null) {
            tell(player, "message.startersdelight.nothing_new", jar.displayName());
            return;
        }
        // Merging cannot be undone and changes the age, so the first click only explains what will happen.
        if (!jar.confirmMerge(player, scoop)) {
            tell(player, "message.startersdelight.confirm_merge", scoop.familyName(), current.familyName(), result.days());
            return;
        }
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BOWL)));
        jar.setContents(contents.merged(result));
        play(level, pos, SoundEvents.HONEY_BLOCK_PLACE);

        boolean mutated = result.genes().mutation().isPresent()
                && current.genes().mutation().isEmpty() && scoop.genes().mutation().isEmpty();
        if (mutated) {
            tell(player, "message.startersdelight.mutated", jar.displayName(), result.genes().mutation().orElseThrow().displayName());
            play(level, pos, SoundEvents.ENCHANTMENT_TABLE_USE);
        } else {
            tell(player, "message.startersdelight.merged", jar.displayName(), result.genes().strainNames());
        }
        level.sendParticles(mutated ? ParticleTypes.WITCH : ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 12, 0.25, 0.25, 0.25, 0);
        if (player instanceof ServerPlayer serverPlayer) {
            ModTriggers.MERGED_STARTERS.get().trigger(serverPlayer);
            if (mutated) ModTriggers.STARTER_MUTATED.get().trigger(serverPlayer);
        }
    }

    private static void takeScoop(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand,
                                  StarterJarBlockEntity jar, @Nullable JarContents contents, Mood mood) {
        if (!mood.isStarter()) {
            tell(player, "message.startersdelight.no_starter");
        } else if (mood == Mood.HUNGRY || mood == Mood.SOUR) {
            tell(player, "message.startersdelight.too_hungry_to_share", jar.displayName());
        } else if (contents.fill() <= 1) {
            tell(player, "message.startersdelight.too_little_to_share", jar.displayName());
        } else {
            ItemStack scoop = new ItemStack(ModItems.STARTER_BOWL.get());
            scoop.set(ModDataComponents.CULTURE, contents.culture().orElseThrow().forSharing());
            scoop.set(ModDataComponents.SCOOPED_BY, player.getGameProfile().getName());
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, scoop));
            jar.setContents(contents.scooped());
            play(level, pos, SoundEvents.HONEY_BLOCK_BREAK);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar) {
            jar.settle();
            player.displayClientMessage(jar.describe(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean isWater(ItemStack stack) {
        return stack.is(Items.WATER_BUCKET) || (stack.is(Items.POTION)
                && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER));
    }

    private static void tell(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }

    private static void play(Level level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar) jar.onPlaced();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Mood mood = state.getValue(MOOD);
        double x = pos.getX() + 0.35 + random.nextDouble() * 0.3;
        double z = pos.getZ() + 0.35 + random.nextDouble() * 0.3;
        if (mood == Mood.HAPPY && random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.85, z, 0, 0.02, 0);
            level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.15F, 0.8F + random.nextFloat() * 0.4F, false);
        } else if (mood == Mood.SOUR && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.MYCELIUM, x, pos.getY() + 0.9, z, 0, 0.05, 0);
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar) stack.applyComponents(jar.collectComponents());
        return stack;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StarterJarBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.STARTER_JAR.get(), StarterJarBlockEntity::serverTick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MOOD, FILL);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
