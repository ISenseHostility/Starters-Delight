package dev.startersdelight.item;

import dev.startersdelight.compat.CompatItem;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModItemData;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Copies the pattern of a carved loaf onto other loaves, so a whole batch looks the same and stacks. */
public class StencilItem extends CompatItem {
    public StencilItem(Properties properties) {
        super(properties);
    }

    /** The stored pattern, or 0 if the stencil is blank. */
    public static long pattern(ItemStack stencil) {
        return ModItemData.STENCIL.getOr(stencil, 0L);
    }

    public static void copyFrom(ItemStack stencil, LoafData loaf, Player player) {
        if (!loaf.isScored()) {
            Mc.actionBar(player, Component.translatable("message.startersdelight.nothing_to_copy"));
            return;
        }
        ModItemData.STENCIL.set(stencil, loaf.pattern());
        Mc.actionBar(player, Component.translatable("message.startersdelight.stencil_copied"));
    }

    @Override
    protected boolean useInAir(ItemStack stencil, Level level, Player player) {
        if (!player.isSecondaryUseActive() || pattern(stencil) == 0L) return false;
        ModItemData.STENCIL.remove(stencil);
        if (!level.isClientSide()) Mc.actionBar(player, Component.translatable("message.startersdelight.stencil_cleared"));
        return true;
    }

    @Override
    protected void addTooltip(ItemStack stack, Consumer<Component> tooltip) {
        String key = pattern(stack) == 0L ? "tooltip.startersdelight.stencil_blank" : "tooltip.startersdelight.stencil_filled";
        tooltip.accept(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        long pattern = pattern(stack);
        return pattern == 0L ? Optional.empty() : Optional.of(new PatternTooltip(pattern));
    }
}
