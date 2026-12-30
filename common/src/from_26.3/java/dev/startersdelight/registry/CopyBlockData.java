package dev.startersdelight.registry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.startersdelight.compat.DataBlockEntity;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Lets the dropped item remember what the block remembered. */
public final class CopyBlockData extends LootItemConditionalFunction {
    public static final MapCodec<CopyBlockData> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, CopyBlockData::new));

    private CopyBlockData(Optional<Holder<LootItemCondition>> condition) {
        super(condition);
    }

    @Override
    public MapCodec<CopyBlockData> codec() {
        return CODEC;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (context.getOptional(LootContextParams.BLOCK_ENTITY) instanceof DataBlockEntity data) data.writeItem(stack);
        return stack;
    }

    /** Minecraft 26.4 asks for this, 26.3 does not know it yet. */
    protected void validateCustom(ValidationContext context) {}
}
