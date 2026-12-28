package dev.startersdelight.item;

import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModItems;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

public class LoafItem extends BlockItem {
    public LoafItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        LoafData data = stack.get(ModDataComponents.LOAF);
        if (data != null) data.addTooltip(tooltip);
        if (stack.is(ModItems.RAW_LOAF.get())) {
            boolean risen = stack.has(ModDataComponents.RISEN);
            tooltip.add(Component.translatable(risen ? "tooltip.startersdelight.risen" : "tooltip.startersdelight.not_risen")
                    .withStyle(risen ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        }
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        LoafData data = stack.get(ModDataComponents.LOAF);
        return data != null && data.isScored() ? Optional.of(new PatternTooltip(data.pattern())) : super.getTooltipImage(stack);
    }
}
