package dev.startersdelight.block;

import com.mojang.serialization.Codec;
import dev.startersdelight.Config;
import dev.startersdelight.compat.DataBlockEntity;
import dev.startersdelight.compat.SaveReader;
import dev.startersdelight.compat.SaveWriter;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Remembers the starter and the carved pattern of a loaf, and how far a raw loaf has risen. */
public class LoafBlockEntity extends DataBlockEntity {
    private static final int UPDATE_INTERVAL = 20;

    private LoafData data = LoafData.DEFAULT;
    private float risenTicks;
    @Nullable
    private WorldClock updated;

    public LoafBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOAF.get(), pos, state, ModItemData.LOAF, "loaf");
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
        else risenTicks += updated.ticksUntil(now) * data.genes().riseSpeed() * Surroundings.riseSpeed(level, worldPosition);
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
    protected void readData(SaveReader in) {
        data = in.read("loaf", LoafData.CODEC).orElse(LoafData.DEFAULT);
        risenTicks = in.read("risen_ticks", Codec.FLOAT).orElse(0.0F);
        updated = in.read("updated", WorldClock.CODEC).orElse(null);
    }

    @Override
    protected void writeData(SaveWriter out) {
        out.write("loaf", LoafData.CODEC, data);
        if (risenTicks > 0) out.write("risen_ticks", Codec.FLOAT, risenTicks);
        if (updated != null) out.write("updated", WorldClock.CODEC, updated);
    }

    @Override
    public void readItem(ItemStack stack) {
        data = ModItemData.LOAF.getOr(stack, LoafData.DEFAULT);
    }

    /** Slices forget the pattern, so all slices of the same bread stack. */
    @Override
    public void writeItem(ItemStack stack) {
        ModItemData.LOAF.set(stack, stack.is(ModItems.SOURDOUGH_SLICE.get()) ? data.withPattern(0L) : data);
        BlockState state = getBlockState();
        if (state.hasProperty(RawLoafBlock.RISE) && RawLoafBlock.isRisen(state)) ModItemData.RISEN.set(stack, Unit.INSTANCE);
    }
}
