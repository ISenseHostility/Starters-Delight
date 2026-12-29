package dev.startersdelight.compat;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** A mob with its own data and size. Turns the mob methods of this Minecraft version into simpler ones. */
public abstract class CompatMob extends PathfinderMob {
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
        getAttribute(Attributes.SCALE).setBaseValue(scale);
        refreshDimensions();
    }

    @Nullable
    protected ItemEntity drop(ItemStack stack) {
        return level() instanceof ServerLevel server ? spawnAtLocation(server, stack) : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        defineData(builder::define);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        writeData(output::store);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        readData(input::read);
    }

    @Override
    @Nullable
    @SuppressWarnings("deprecation")
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        onSpawned(level);
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected void dropEquipment(ServerLevel level) {
        super.dropEquipment(level);
        dropPossessions();
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }
}
