package dev.startersdelight.block;

import dev.startersdelight.Config;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Remembers the starter and the carved pattern of a loaf, and how far a raw loaf has risen. */
public class LoafBlockEntity extends BlockEntity {
    private static final int UPDATE_INTERVAL = 20;

    private LoafData data = LoafData.DEFAULT;
    private float risenTicks;
    @Nullable
    private WorldClock updated;

    public LoafBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOAF.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, LoafBlockEntity loaf) {
        if ((level.getGameTime() + pos.asLong()) % UPDATE_INTERVAL == 0) loaf.settleRise();
    }

    public LoafData data() {
        return data;
    }

    public void setData(LoafData newData) {
        data = newData;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Lets a raw loaf rise for the time since the last update. */
    public void settleRise() {
        BlockState state = getBlockState();
        if (level == null || !state.hasProperty(RawLoafBlock.RISE) || RawLoafBlock.isRisen(state)) return;
        WorldClock now = WorldClock.now(level);
        if (updated == null) setChanged();
        else risenTicks += updated.ticksUntil(now) * data.strain().riseSpeed() * Surroundings.riseSpeed(level, worldPosition);
        updated = now;

        float progress = riseProgress();
        int rise = progress >= 1.0F ? RawLoafBlock.FULLY_RISEN : progress >= 0.5F ? 1 : 0;
        if (rise != state.getValue(RawLoafBlock.RISE)) {
            level.setBlock(worldPosition, state.setValue(RawLoafBlock.RISE, rise), Block.UPDATE_ALL);
        }
    }

    public float riseProgress() {
        long needed = Config.riseTicks();
        return needed <= 0 ? 1.0F : Math.min(1.0F, risenTicks / needed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        data = tag.contains("loaf") ? LoafData.CODEC.parse(ops, tag.get("loaf")).result().orElse(LoafData.DEFAULT) : LoafData.DEFAULT;
        risenTicks = tag.getFloat("risen_ticks");
        updated = tag.contains("updated") ? WorldClock.CODEC.parse(ops, tag.get("updated")).result().orElse(null) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        tag.put("loaf", LoafData.CODEC.encodeStart(ops, data).getOrThrow());
        if (risenTicks > 0) tag.putFloat("risen_ticks", risenTicks);
        if (updated != null) tag.put("updated", WorldClock.CODEC.encodeStart(ops, updated).getOrThrow());
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        data = input.getOrDefault(ModDataComponents.LOAF, LoafData.DEFAULT);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(ModDataComponents.LOAF, data);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("loaf");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(connection, packet, registries);
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }
}
