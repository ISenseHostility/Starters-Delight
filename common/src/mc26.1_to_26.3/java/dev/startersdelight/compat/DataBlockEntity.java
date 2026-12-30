package dev.startersdelight.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers something, keeps clients up to date about it, and passes it on to its item and back. */
public abstract class DataBlockEntity extends SyncedBlockEntity {
    /**
     * @param itemData what the item of this block remembers
     * @param savedAs  the name under which the block saves the same thing
     */
    protected DataBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, ItemData<?> itemData, String savedAs) {
        super(type, pos, state, itemData, savedAs);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
