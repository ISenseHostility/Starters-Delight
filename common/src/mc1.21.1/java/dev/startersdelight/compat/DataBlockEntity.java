package dev.startersdelight.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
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
    private final ItemData<?> itemData;
    private final String savedAs;

    /**
     * @param itemData what the item of this block remembers
     * @param savedAs  the name under which the block saves the same thing
     */
    protected DataBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, ItemData<?> itemData, String savedAs) {
        super(type, pos, state);
        this.itemData = itemData;
        this.savedAs = savedAs;
    }

    protected abstract void readData(SaveReader in);

    protected abstract void writeData(SaveWriter out);

    /** Takes over what the placed item remembers. */
    public abstract void readItem(ItemStack stack);

    /** Lets an item remember this block. */
    public abstract void writeItem(ItemStack stack);

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readData(new NbtData(tag, registries.createSerializationContext(NbtOps.INSTANCE)));
        // The strain tints the model, so the chunk has to be drawn again once the data is here.
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeData(new NbtData(tag, registries.createSerializationContext(NbtOps.INSTANCE)));
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(savedAs);
    }

    /** Tells the game that this block takes care of these, or it would save them a second time. */
    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        components.get(itemData.type());
        components.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        ItemStack stack = new ItemStack(getBlockState().getBlock());
        writeItem(stack);
        copy(itemData.type(), stack, builder);
        copy(DataComponents.CUSTOM_NAME, stack, builder);
    }

    private static <T> void copy(DataComponentType<T> type, ItemStack from, DataComponentMap.Builder to) {
        T value = from.get(type);
        if (value != null) to.set(type, value);
    }
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
