package dev.startersdelight.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Everything in {@link DataBlockEntity} that is the same in all 26.x versions. */
abstract class SyncedBlockEntity extends BlockEntity {
    private final ItemData<?> itemData;
    private final String savedAs;

    SyncedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, ItemData<?> itemData, String savedAs) {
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
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        readData(input::read);
        // The strain tints the model, so the chunk has to be drawn again once the data is here.
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        writeData(output::store);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput output) {
        output.discard(savedAs);
    }

    /** Tells the game that this block takes care of these, or it would save them a second time. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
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
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
