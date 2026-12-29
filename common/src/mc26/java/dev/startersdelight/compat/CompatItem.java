package dev.startersdelight.compat;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Hides that items get their tooltip and their clicks in a different way in every Minecraft version. */
public abstract class CompatItem extends Item {
    protected CompatItem(Properties properties) {
        super(properties);
    }

    /** Lines below the name of the item. */
    protected abstract void addTooltip(ItemStack stack, Consumer<Component> tooltip);

    /** Returns true if using the item without pointing at anything did something. */
    protected boolean useInAir(ItemStack stack, Level level, Player player) {
        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return useInAir(player.getItemInHand(hand), level, player) ? InteractionResult.SUCCESS : super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        addTooltip(stack, tooltip);
    }
}
