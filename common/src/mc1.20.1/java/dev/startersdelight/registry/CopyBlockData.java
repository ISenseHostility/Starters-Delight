package dev.startersdelight.registry;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import dev.startersdelight.compat.DataBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Lets the dropped item remember what the block remembered. */
public final class CopyBlockData extends LootItemConditionalFunction {
    private CopyBlockData(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    public LootItemFunctionType getType() {
        return ModLootFunctions.COPY_BLOCK_DATA.get();
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (context.getParamOrNull(LootContextParams.BLOCK_ENTITY) instanceof DataBlockEntity data) data.writeItem(stack);
        return stack;
    }

    public static class Serializer extends LootItemConditionalFunction.Serializer<CopyBlockData> {
        @Override
        public CopyBlockData deserialize(JsonObject json, JsonDeserializationContext context, LootItemCondition[] conditions) {
            return new CopyBlockData(conditions);
        }
    }
}
