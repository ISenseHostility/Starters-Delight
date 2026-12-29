package dev.startersdelight.item;

import dev.startersdelight.compat.CompatItem;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.effect.StrainTraits;
import dev.startersdelight.registry.ModItemData;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class LoafSliceItem extends CompatItem {
    public LoafSliceItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        // Read first: eating shrinks the stack, and an empty stack remembers nothing.
        LoafData data = ModItemData.LOAF.getOr(stack, LoafData.DEFAULT);
        ItemStack result = super.finishUsingItem(stack, level, eater);
        StrainTraits.apply(eater, data);
        return result;
    }

    @Override
    protected void addTooltip(ItemStack stack, Consumer<Component> tooltip) {
        LoafData data = ModItemData.LOAF.get(stack);
        if (data != null) data.addTooltip(tooltip);
    }
}
