package dev.startersdelight.entity;

import com.mojang.serialization.Codec;
import dev.startersdelight.compat.CompatMob;
import dev.startersdelight.compat.DataDefiner;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.compat.PlayerItems;
import dev.startersdelight.compat.SaveReader;
import dev.startersdelight.compat.SaveWriter;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Strain;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.item.StarterJarItem;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModTags;
import dev.startersdelight.registry.ModTriggers;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A starter that was neglected for so long that it went looking for food itself. It carries its whole culture along, so
 * it can be fed and put back into a jar. If it dies, a scoop of it stays behind.
 */
public class DoughBlob extends CompatMob {
    /** Meals until it calms down. The same amount of flour that would have rescued it inside the jar. */
    public static final int MEALS_TO_CALM = JarContents.SOUR_RESCUE_FLOUR;

    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(DoughBlob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MEALS = SynchedEntityData.defineId(DoughBlob.class, EntityDataSerializers.INT);

    private static final float HEAL_PER_MEAL = 4.0F;

    private Culture culture = Culture.of(Strain.MEADOW, 0);
    private int size = 1;

    // Squash and stretch, client only.
    private float squish;
    private float oldSquish;
    private float targetSquish;
    private boolean wasOnGround;

    public DoughBlob(EntityType<? extends DoughBlob> type, Level level) {
        super(type, level);
        moveControl = new HopControl(this);
    }

    public static AttributeSupplier.Builder attributes() {
        return Mc.mobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.35);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        goalSelector.addGoal(2, new EatDroppedFoodGoal(this));
        goalSelector.addGoal(3, Mc.temptGoal(this, 1.0, ModTags.DOUGH_BLOB_FOOD, this::wantsFood));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------ leaving the jar

    /** Puts a runaway starter on one side of its jar. Returns false if there is no room. */
    public static boolean climbOut(ServerLevel level, BlockPos jar, Direction side, JarContents contents) {
        DoughBlob blob = Mc.create(ModEntities.DOUGH_BLOB.get(), level);
        if (blob == null || contents.culture().isEmpty()) return false;
        blob.become(contents.culture().get(), contents.fill());
        Vec3 spot = side == Direction.UP ? Vec3.upFromBottomCenterOf(jar, 0.85) : Vec3.atBottomCenterOf(jar.relative(side));
        Mc.place(blob, spot, level.getRandom().nextFloat() * 360.0F);
        if (!level.noCollision(blob) || !level.addFreshEntity(blob)) return false;
        float angle = level.getRandom().nextFloat() * Mth.TWO_PI;
        blob.setDeltaMovement(Mth.cos(angle) * 0.15, 0.35, Mth.sin(angle) * 0.15);
        level.playSound(null, jar, SoundEvents.SLIME_JUMP, SoundSource.NEUTRAL, 1.0F, 0.8F);
        crumbs(level, spot, 16);
        return true;
    }

    /** The warning before a starter climbs out: something is moving in that jar. */
    public static void wobble(ServerLevel level, Vec3 lid) {
        level.playSound(null, lid.x, lid.y, lid.z, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.6F, 0.7F);
        crumbs(level, lid, 3);
    }

    private static void crumbs(ServerLevel level, Vec3 pos, int count) {
        level.sendParticles(crumb(), pos.x, pos.y, pos.z, count, 0.2, 0.05, 0.2, 0.05);
    }

    private static ParticleOptions crumb() {
        return Mc.itemParticle(new ItemStack(ModItems.RAW_LOAF.get()));
    }

    private void become(Culture newCulture, int newSize) {
        culture = newCulture;
        entityData.set(COLOR, newCulture.genes().color());
        if (!newCulture.name().isEmpty()) setCustomName(Component.literal(newCulture.name()));
        grow(newSize);
    }

    private void grow(int newSize) {
        size = Math.max(1, Math.min(newSize, JarContents.MAX_FILL));
        // Never wider than a block, so it fits wherever its jar did.
        setBodyScale(0.65F + 0.17F * size);
    }

    @Override
    protected void onSpawned(ServerLevelAccessor level) {
        become(Culture.of(Strain.forBiome(level.getBiome(blockPosition())), 0), 1 + random.nextInt(JarContents.MAX_FILL));
    }

    // ------------------------------------------------------------ feeding and catching

    public static boolean isFood(ItemStack stack) {
        return stack.is(ModTags.DOUGH_BLOB_FOOD);
    }

    public Culture culture() {
        return culture;
    }

    public int size() {
        return size;
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public boolean isCalm() {
        return entityData.get(MEALS) >= MEALS_TO_CALM;
    }

    /** A calm blob still likes to eat until it is as big as it can get. */
    boolean wantsFood() {
        return !isCalm() || size < JarContents.MAX_FILL;
    }

    void eat(ItemStack food) {
        entityData.set(MEALS, Math.min(MEALS_TO_CALM, entityData.get(MEALS) + 1));
        grow(size + 1);
        heal(HEAL_PER_MEAL);
        playSound(Mc.sound("entity.generic.eat"), 0.8F, 0.8F + random.nextFloat() * 0.3F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(Mc.itemParticle(food), getX(), getY(0.6), getZ(), 8, 0.2, 0.1, 0.2, 0.05);
            if (isCalm()) server.sendParticles(ParticleTypes.HEART, getX(), getY(1.0), getZ(), 3, 0.3, 0.2, 0.3, 0);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack) && wantsFood()) {
            if (!level().isClientSide()) {
                eat(stack);
                PlayerItems.use(stack, 1, player);
            }
            return Mc.handled(level());
        }
        if (stack.is(ModItems.STARTER_JAR.get()) && !ModItemData.JAR.has(stack)) {
            if (!level().isClientSide()) putIntoJar(player, hand, stack);
            return Mc.handled(level());
        }
        return super.mobInteract(player, hand);
    }

    private void putIntoJar(Player player, InteractionHand hand, ItemStack jar) {
        if (!isCalm()) {
            Mc.actionBar(player, Component.translatable("message.startersdelight.blob_too_wild",
                    getDisplayName(), MEALS_TO_CALM - entityData.get(MEALS)));
            playSound(SoundEvents.SLIME_SQUISH_SMALL, 1.0F, 1.2F);
            return;
        }
        JarContents contents = JarContents.starter(namedCulture(), Optional.of(WorldClock.now(level()))).withFill(size);
        player.setItemInHand(hand, ItemUtils.createFilledResult(jar, player, StarterJarItem.filled(contents)));
        level().playSound(null, blockPosition(), SoundEvents.BUCKET_FILL_TADPOLE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        if (player instanceof ServerPlayer serverPlayer) ModTriggers.CAUGHT_DOUGH_BLOB.get().trigger(serverPlayer);
        Mc.dropLeash(this);
        discard();
    }

    /** The culture under its current name. Somebody may have used a name tag since it left the jar. */
    private Culture namedCulture() {
        return hasCustomName() ? culture.withName(getCustomName().getString()) : culture;
    }

    /**
     * Leaves a scoop behind, so a starter that took months to raise is never lost to one accident. This is a possession
     * rather than loot, so it also drops when the doMobLoot game rule is off.
     */
    @Override
    protected void dropPossessions() {
        ItemStack scoop = new ItemStack(ModItems.STARTER_BOWL.get());
        ModItemData.CULTURE.set(scoop, namedCulture().forSharing());
        ItemEntity item = drop(scoop);
        if (item != null) {
            // Whatever killed the blob, often lava, must not get the scoop as well. And nobody may be around to pick it up.
            Mc.protect(item);
            item.setUnlimitedLifetime();
        }
    }

    // ------------------------------------------------------------ looks and sounds

    @Override
    public void tick() {
        oldSquish = squish;
        squish += (targetSquish - squish) * 0.5F;
        super.tick();
        // Soft landings: no fall damage, and hopping across a field does not trample it.
        resetFallDistance();
        if (onGround() && !wasOnGround) {
            targetSquish = -0.5F;
            if (level().isClientSide()) {
                for (int i = 0; i < 4; i++) level().addParticle(crumb(), getRandomX(0.6), getY() + 0.05, getRandomZ(0.6), 0, 0.05, 0);
            } else if (!isSilent()) {
                playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.35F, 0.8F + random.nextFloat() * 0.2F);
            }
        } else if (!onGround() && wasOnGround) {
            targetSquish = 1.0F;
        }
        wasOnGround = onGround();
        targetSquish *= 0.6F;
    }

    public float squish(float partialTick) {
        return Mth.lerp(partialTick, oldSquish, squish);
    }

    void playHopSound() {
        playSound(SoundEvents.SLIME_JUMP_SMALL, 0.35F, 0.7F + random.nextFloat() * 0.2F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    // ------------------------------------------------------------ rules of its life

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void defineData(DataDefiner definer) {
        definer.define(COLOR, LoafData.DEFAULT.genes().color());
        definer.define(MEALS, 0);
    }

    @Override
    protected void writeData(SaveWriter out) {
        out.write("culture", Culture.CODEC, culture);
        out.write("size", Codec.INT, size);
        out.write("meals", Codec.INT, entityData.get(MEALS));
    }

    @Override
    protected void readData(SaveReader in) {
        in.read("culture", Culture.CODEC).ifPresent(saved -> {
            culture = saved;
            entityData.set(COLOR, saved.genes().color());
        });
        in.read("size", Codec.INT).ifPresent(this::grow);
        entityData.set(MEALS, Math.max(0, Math.min(in.read("meals", Codec.INT).orElse(0), MEALS_TO_CALM)));
    }
}
