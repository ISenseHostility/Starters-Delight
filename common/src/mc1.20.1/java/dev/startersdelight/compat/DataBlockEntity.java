package dev.startersdelight.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers something, keeps clients up to date about it, and passes it on to its item and back. */
public abstract class DataBlockEntity extends BlockEntity {
    protected DataBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, ItemData<?> itemData, String savedAs) {
        super(type, pos, state);
    }

    protected abstract void readData(SaveReader in);

    protected abstract void writeData(SaveWriter out);

    /** Takes over what the placed item remembers. */
    public abstract void readItem(ItemStack stack);

    /** Lets an item remember this block. */
    public abstract void writeItem(ItemStack stack);

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readData(new NbtData(tag, NbtOps.INSTANCE));
        // The strain tints the model, so the chunk has to be drawn again once the data is here.
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeData(new NbtData(tag, NbtOps.INSTANCE));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
