package dev.startersdelight.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** A mob with its own data and size. Turns the mob methods of this Minecraft version into simpler ones. */
public abstract class CompatMob extends PathfinderMob {
    /** There is no scale attribute before Minecraft 1.20.5. */
    private static final EntityDataAccessor<Float> BODY_SCALE = SynchedEntityData.defineId(CompatMob.class, EntityDataSerializers.FLOAT);
    private static final float EYE_HEIGHT = 0.58F;

    protected CompatMob(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    /** Starting values of synced data. Runs while the mob is still being created. */
    protected abstract void defineData(DataDefiner definer);

    protected abstract void readData(SaveReader in);

    protected abstract void writeData(SaveWriter out);

    /** The mob was just put into the world by a spawn egg or a command, not loaded from a save. */
    protected abstract void onSpawned(ServerLevelAccessor level);

    /** Drops what the mob carries around, no matter how it died. */
    protected abstract void dropPossessions();

    protected void setBodyScale(float scale) {
        entityData.set(BODY_SCALE, scale);
        refreshDimensions();
    }

    @Override
    public float getScale() {
        return entityData.get(BODY_SCALE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BODY_SCALE.equals(key)) refreshDimensions();
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * EYE_HEIGHT;
    }

    @Nullable
    protected ItemEntity drop(ItemStack stack) {
        return spawnAtLocation(stack);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BODY_SCALE, 1.0F);
        defineData(entityData::define);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        writeData(new NbtData(tag, NbtOps.INSTANCE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        readData(new NbtData(tag, NbtOps.INSTANCE));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        onSpawned(level);
        return super.finalizeSpawn(level, difficulty, reason, group, tag);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        dropPossessions();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }
}
