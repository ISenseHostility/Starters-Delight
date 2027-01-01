package dev.startersdelight.compat;

import dev.startersdelight.StartersDelight;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.Vec3;

/** Small things that every Minecraft version does a little differently. */
public final class Mc {
    private Mc() {}

    // ------------------------------------------------------------ names and registries

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(StartersDelight.MOD_ID, path);
    }

    public static <T> TagKey<T> tag(ResourceKey<? extends Registry<T>> registry, String path) {
        return TagKey.create(registry, id(path));
    }

    /** A sound of the game itself. */
    public static SoundEvent sound(String path) {
        return BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace(path));
    }

    /** Runs once everything is registered. */
    public static void afterRegistration() {}

    // ------------------------------------------------------------ properties

    public static BlockBehaviour.Properties blockProperties(String name, BlockSound sound) {
        return NewerProperties.block(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name))), sound);
    }

    public static Item.Properties itemProperties(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    public static Item.Properties blockItemProperties(String name) {
        return itemProperties(name).useBlockDescriptionPrefix();
    }

    public static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    /** The colours are part of the texture since Minecraft 1.21.5. */
    public static Item spawnEgg(EntityType<? extends Mob> type, int background, int spots, Item.Properties properties) {
        return NewerProperties.spawnEgg(type, properties);
    }

    /** MISC, so mobs of this type never count towards a spawning limit. */
    public static <T extends Entity> EntityType<T> entityType(String name, EntityType.EntityFactory<T> factory, float width, float height, float eyeHeight) {
        return EntityType.Builder.of(factory, MobCategory.MISC).sized(width, height).eyeHeight(eyeHeight).clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, id(name)));
    }

    // ------------------------------------------------------------ items

    /** The name a player gave to an item, or an empty text. */
    public static String customName(ItemStack stack) {
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        return name == null ? "" : name.getString();
    }

    public static void setCustomName(ItemStack stack, String name) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
    }

    public static boolean isWaterBottle(ItemStack stack) {
        return stack.is(Items.POTION) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER);
    }

    public static ParticleOptions itemParticle(ItemStack stack) {
        return new ItemParticleOption(ParticleTypes.ITEM, stack.getItem());
    }

    // ------------------------------------------------------------ players

    /** Shows a short text above the hotbar. */
    public static void actionBar(Player player, Component text) {
        player.sendOverlayMessage(text);
    }

    /** Puts an item into the inventory, or on the ground if that is full. Only for the server. */
    public static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) NewerProperties.drop(player, stack);
    }

    public static InteractionResult handled(Level level) {
        return InteractionResult.SUCCESS;
    }

    public static boolean canReach(Player player, BlockPos pos) {
        return player.isWithinBlockInteractionRange(pos, 1.0);
    }

    public static void damageHeldItem(Player player, InteractionHand hand) {
        player.getItemInHand(hand).hurtAndBreak(1, player, hand);
    }

    // ------------------------------------------------------------ effects

    /** Returns false if no mod adds this effect. */
    public static boolean giveEffect(LivingEntity entity, String effect, int ticks) {
        Optional<? extends Holder<MobEffect>> found = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(effect));
        found.ifPresent(type -> entity.addEffect(new MobEffectInstance(type, ticks)));
        return found.isPresent();
    }

    public static boolean isHarmful(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }

    // ------------------------------------------------------------ world

    public static long dayTime(Level level) {
        return level.getOverworldClockTime();
    }

    public static boolean isSnowy(Level level, BlockPos pos) {
        return level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel());
    }

    public static Optional<String> biomeId(Holder<Biome> biome) {
        return biome.unwrapKey().map(key -> key.identifier().toString());
    }

    // ------------------------------------------------------------ mobs

    public static AttributeSupplier.Builder mobAttributes() {
        return Mob.createMobAttributes().add(Attributes.TEMPT_RANGE, 10.0);
    }

    public static <T extends Entity> T create(EntityType<T> type, ServerLevel level) {
        return type.create(level, EntitySpawnReason.EVENT);
    }

    public static void place(Entity entity, Vec3 pos, float yaw) {
        entity.snapTo(pos.x, pos.y, pos.z, yaw, 0.0F);
    }

    /** Nothing but the void and creative players can destroy it. */
    public static void protect(Entity entity) {
        NewerProperties.protect(entity);
    }

    public static void dropLeash(Mob mob) {
        if (mob.isLeashed()) mob.dropLeash();
    }

    /** Follows players who hold this food, as long as the mob is hungry. */
    public static Goal temptGoal(PathfinderMob mob, double speed, TagKey<Item> food, BooleanSupplier hungry) {
        return new TemptGoal(mob, speed, stack -> hungry.getAsBoolean() && stack.is(food), false);
    }
}
