package dev.startersdelight.item;

import dev.startersdelight.compat.CompatItem;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.registry.ModItemData;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A scoop of starter: mix it into dough, or start a new jar with it. */
public class StarterBowlItem extends CompatItem {
    public StarterBowlItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Culture culture = ModItemData.CULTURE.get(stack);
        return culture == null || culture.name().isEmpty()
                ? super.getName(stack)
                : Component.translatable("item.startersdelight.starter_bowl.named", culture.name());
    }

    @Override
    protected void addTooltip(ItemStack stack, Consumer<Component> tooltip) {
        Culture culture = ModItemData.CULTURE.get(stack);
        if (culture == null) return;
        culture.addTooltip(tooltip);
        String giver = ModItemData.SCOOPED_BY.getOr(stack, "");
        if (!giver.isEmpty()) {
            tooltip.accept(Component.translatable("tooltip.startersdelight.scooped_by", giver).withStyle(ChatFormatting.DARK_GRAY));
        }
        // Two lines, because Fabric 1.20.1 does not break long ones
        tooltip.accept(Component.translatable("tooltip.startersdelight.bowl_hint").withStyle(ChatFormatting.DARK_GREEN));
        tooltip.accept(Component.translatable("tooltip.startersdelight.bowl_hint_more").withStyle(ChatFormatting.DARK_GREEN));
    }
}
