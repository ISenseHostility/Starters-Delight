package dev.startersdelight.registry;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.startersdelight.culture.LoafData;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Removes the carved pattern from dropped slices, so they stack with slices cut by knife. */
public class ForgetPatternFunction extends LootItemConditionalFunction {
    public static final MapCodec<ForgetPatternFunction> CODEC =
            RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, ForgetPatternFunction::new));

    private ForgetPatternFunction(List<LootItemCondition> conditions) {
        super(conditions);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        LoafData data = stack.get(ModDataComponents.LOAF);
        if (data != null) stack.set(ModDataComponents.LOAF, data.withPattern(0L));
        return stack;
    }

    @Override
    public LootItemFunctionType<ForgetPatternFunction> getType() {
        return ModLootFunctions.FORGET_PATTERN.get();
    }
}
