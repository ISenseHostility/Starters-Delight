package dev.startersdelight.item;

import dev.startersdelight.compat.CompatBlockItem;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class LoafItem extends CompatBlockItem {
    public LoafItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    protected void addTooltip(ItemStack stack, Consumer<Component> tooltip) {
        LoafData data = ModItemData.LOAF.get(stack);
        if (data != null) data.addTooltip(tooltip);
        if (stack.is(ModItems.RAW_LOAF.get())) {
            boolean risen = ModItemData.RISEN.has(stack);
            tooltip.accept(Component.translatable(risen ? "tooltip.startersdelight.risen" : "tooltip.startersdelight.not_risen")
                    .withStyle(risen ? ChatFormatting.GREEN : ChatFormatting.YELLOW));
        }
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        LoafData data = ModItemData.LOAF.get(stack);
        return data != null && data.isScored() ? Optional.of(new PatternTooltip(data.pattern())) : super.getTooltipImage(stack);
    }
}
