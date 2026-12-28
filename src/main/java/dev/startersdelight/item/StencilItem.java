package dev.startersdelight.item;

import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModDataComponents;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Copies the pattern of a carved loaf onto other loaves, so a whole batch looks the same and stacks. */
public class StencilItem extends Item {
    public StencilItem(Properties properties) {
        super(properties);
    }

    /** The stored pattern, or 0 if the stencil is blank. */
    public static long pattern(ItemStack stencil) {
        return stencil.getOrDefault(ModDataComponents.STENCIL, 0L);
    }

    public static void copyFrom(ItemStack stencil, LoafData loaf, Player player) {
        if (!loaf.isScored()) {
            player.displayClientMessage(Component.translatable("message.startersdelight.nothing_to_copy"), true);
            return;
        }
        stencil.set(ModDataComponents.STENCIL, loaf.pattern());
        player.displayClientMessage(Component.translatable("message.startersdelight.stencil_copied"), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stencil = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || pattern(stencil) == 0L) return InteractionResultHolder.pass(stencil);
        stencil.remove(ModDataComponents.STENCIL);
        if (!level.isClientSide) player.displayClientMessage(Component.translatable("message.startersdelight.stencil_cleared"), true);
        return InteractionResultHolder.sidedSuccess(stencil, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = pattern(stack) == 0L ? "tooltip.startersdelight.stencil_blank" : "tooltip.startersdelight.stencil_filled";
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        long pattern = pattern(stack);
        return pattern == 0L ? Optional.empty() : Optional.of(new PatternTooltip(pattern));
    }
}
