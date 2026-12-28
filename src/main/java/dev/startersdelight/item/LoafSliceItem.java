package dev.startersdelight.item;

import dev.startersdelight.culture.LoafData;
import dev.startersdelight.effect.StrainTraits;
import dev.startersdelight.registry.ModDataComponents;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class LoafSliceItem extends Item {
    public LoafSliceItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        // Read first: eating shrinks the stack, and an empty stack has no components.
        LoafData data = stack.getOrDefault(ModDataComponents.LOAF, LoafData.DEFAULT);
        ItemStack result = super.finishUsingItem(stack, level, eater);
        StrainTraits.apply(eater, data);
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        LoafData data = stack.get(ModDataComponents.LOAF);
        if (data != null) data.addTooltip(tooltip);
    }
}
