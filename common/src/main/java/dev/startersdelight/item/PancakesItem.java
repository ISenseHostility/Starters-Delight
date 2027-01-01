package dev.startersdelight.item;

import dev.startersdelight.compat.CompatItem;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.effect.StrainTraits;
import dev.startersdelight.registry.ModItemData;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** What becomes of leftover starter: no dough and no rising, but only half the effect of bread. Served in the bowl of the scoop. */
public class PancakesItem extends CompatItem {
    private static final float SHARE = 0.5F;

    public PancakesItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        // Read first: eating shrinks the stack, and an empty stack remembers nothing.
        LoafData data = ModItemData.LOAF.getOr(stack, LoafData.DEFAULT);
        ItemStack rest = super.finishUsingItem(stack, level, eater);
        StrainTraits.apply(eater, data, SHARE);
        if (eater instanceof Player player && player.getAbilities().instabuild) return rest;
        ItemStack bowl = new ItemStack(Items.BOWL);
        if (rest.isEmpty()) return bowl;
        if (eater instanceof Player player && !level.isClientSide()) Mc.give(player, bowl);
        return rest;
    }

    @Override
    protected void addTooltip(ItemStack stack, Consumer<Component> tooltip) {
        LoafData data = ModItemData.LOAF.get(stack);
        if (data == null) return;
        data.addTooltip(tooltip);
        tooltip.accept(Component.translatable("tooltip.startersdelight.half_strength").withStyle(ChatFormatting.DARK_GRAY));
    }
}
