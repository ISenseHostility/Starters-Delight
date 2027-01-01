package dev.startersdelight.compat;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItems;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;

/** Small things that every Minecraft version does a little differently. */
public final class Mc {
    private Mc() {}

    // ------------------------------------------------------------ names and registries

    public static ResourceLocation id(String path) {
        return new ResourceLocation(StartersDelight.MOD_ID, path);
    }

    public static <T> TagKey<T> tag(ResourceKey<? extends Registry<T>> registry, String path) {
        return TagKey.create(registry, id(path));
    }

    /** A sound of the game itself. */
    public static SoundEvent sound(String path) {
        return BuiltInRegistries.SOUND_EVENT.get(new ResourceLocation(path));
    }

    /** Runs once everything is registered. */
    public static void afterRegistration() {
        DispenserBlock.registerBehavior(ModItems.DOUGH_BLOB_SPAWN_EGG.get(), new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource source, ItemStack egg) {
                Direction direction = source.getBlockState().getValue(DispenserBlock.FACING);
                Entity blob = ModEntities.DOUGH_BLOB.get().spawn(source.getLevel(), egg, null, source.getPos().relative(direction),
                        MobSpawnType.DISPENSER, direction != Direction.UP, false);
                if (blob != null) egg.shrink(1);
                return egg;
            }
        });
    }

    // ------------------------------------------------------------ properties

    public static BlockBehaviour.Properties blockProperties(String name, BlockSound sound) {
        return BlockBehaviour.Properties.of().sound(switch (sound) {
            case GLASS -> SoundType.GLASS;
            case SLIME -> SoundType.SLIME_BLOCK;
            case WOOL -> SoundType.WOOL;
        }).pushReaction(PushReaction.DESTROY);
    }

    public static Item.Properties itemProperties(String name) {
        return new Item.Properties();
    }

    public static Item.Properties blockItemProperties(String name) {
        return new Item.Properties();
    }

    public static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).build();
    }

    public static Item spawnEgg(EntityType<? extends Mob> type, int background, int spots, Item.Properties properties) {
        return new SpawnEggItem(type, background, spots, properties);
    }

    /** MISC, so mobs of this type never count towards a spawning limit. */
    public static <T extends Entity> EntityType<T> entityType(String name, EntityType.EntityFactory<T> factory, float width, float height, float eyeHeight) {
        // The game only uses this name to look for converters of old saves. It has none for mods, and complains in the log.
        return EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).clientTrackingRange(8).build("minecraft:slime");
    }

    // ------------------------------------------------------------ items

    /** The name a player gave to an item, or an empty text. */
    public static String customName(ItemStack stack) {
        return stack.hasCustomHoverName() ? stack.getHoverName().getString() : "";
    }

    public static void setCustomName(ItemStack stack, String name) {
        stack.setHoverName(Component.literal(name));
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return stack.is(Items.POTION) && PotionUtils.getPotion(stack) == Potions.WATER;
    }

    public static ParticleOptions itemParticle(ItemStack stack) {
        return new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1));
    }

    // ------------------------------------------------------------ players

    /** Shows a short text above the hotbar. */
    public static void actionBar(Player player, Component text) {
        player.displayClientMessage(text, true);
    }

    /** Puts an item into the inventory, or on the ground if that is full. Only for the server. */
    public static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public static InteractionResult handled(Level level) {
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static boolean canReach(Player player, BlockPos pos) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0;
    }

    public static void damageHeldItem(Player player, InteractionHand hand) {
        player.getItemInHand(hand).hurtAndBreak(1, player, owner -> owner.broadcastBreakEvent(hand));
    }

    // ------------------------------------------------------------ effects

    /** Returns false if no mod adds this effect. */
    public static boolean giveEffect(LivingEntity entity, String effect, int ticks) {
        Optional<MobEffect> found = BuiltInRegistries.MOB_EFFECT.getOptional(new ResourceLocation(effect));
        found.ifPresent(type -> entity.addEffect(new MobEffectInstance(type, ticks)));
        return found.isPresent();
    }

    public static boolean isHarmful(MobEffectInstance effect) {
        return effect.getEffect().getCategory() == MobEffectCategory.HARMFUL;
    }

    // ------------------------------------------------------------ world

    public static long dayTime(Level level) {
        return level.getDayTime();
    }

    public static boolean isSnowy(Level level, BlockPos pos) {
        return level.getBiome(pos).value().coldEnoughToSnow(pos);
    }

    public static Optional<String> biomeId(Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> key.location().toString());
    }

    // ------------------------------------------------------------ mobs

    public static AttributeSupplier.Builder mobAttributes() {
        return Mob.createMobAttributes();
    }

    public static <T extends Entity> T create(EntityType<T> type, ServerLevel level) {
        return type.create(level);
    }

    public static void place(Entity entity, Vec3 pos, float yaw) {
        entity.moveTo(pos.x, pos.y, pos.z, yaw, 0.0F);
    }

    /** Nothing but the void and creative players can destroy it. */
    public static void protect(Entity entity) {
        entity.setInvulnerable(true);
    }

    public static void dropLeash(Mob mob) {
        if (mob.isLeashed()) mob.dropLeash(true, true);
    }

    /** Follows players who hold this food, as long as the mob is hungry. */
    public static Goal temptGoal(PathfinderMob mob, double speed, TagKey<Item> food, BooleanSupplier hungry) {
        return new TemptGoal(mob, speed, Ingredient.of(food), false) {
            @Override
            public boolean canUse() {
                return hungry.getAsBoolean() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return hungry.getAsBoolean() && super.canContinueToUse();
            }
        };
    }
}
