package dev.startersdelight.registry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.startersdelight.compat.DataBlockEntity;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Lets the dropped item remember what the block remembered. */
public final class CopyBlockData extends LootItemConditionalFunction {
    public static final MapCodec<CopyBlockData> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, CopyBlockData::new));

    private CopyBlockData(List<LootItemCondition> conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType<CopyBlockData> getType() {
        return ModLootFunctions.COPY_BLOCK_DATA.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (context.getParamOrNull(LootContextParams.BLOCK_ENTITY) instanceof DataBlockEntity data) data.writeItem(stack);
        return stack;
    }
}
