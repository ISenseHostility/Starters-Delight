package dev.startersdelight.item;

import dev.startersdelight.culture.Culture;
import dev.startersdelight.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A scoop of starter: mix it into dough, or start a new jar with it. */
public class StarterBowlItem extends Item {
    public StarterBowlItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Culture culture = stack.get(ModDataComponents.CULTURE);
        return culture == null || culture.name().isEmpty()
                ? super.getName(stack)
                : Component.translatable("item.startersdelight.starter_bowl.named", culture.name());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Culture culture = stack.get(ModDataComponents.CULTURE);
        if (culture == null) return;
        culture.addTooltip(tooltip);
        String giver = stack.getOrDefault(ModDataComponents.SCOOPED_BY, "");
        if (!giver.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.startersdelight.scooped_by", giver).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.startersdelight.bowl_hint").withStyle(ChatFormatting.DARK_GREEN));
    }
}
