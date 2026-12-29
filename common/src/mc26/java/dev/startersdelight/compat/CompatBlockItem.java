package dev.startersdelight.compat;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** Hides that items get their tooltip in a different way in every Minecraft version. */
public abstract class CompatBlockItem extends BlockItem {
    protected CompatBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Lines below the name of the item. */
    protected abstract void addTooltip(ItemStack stack, Consumer<Component> tooltip);

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        addTooltip(stack, tooltip);
    }
}
