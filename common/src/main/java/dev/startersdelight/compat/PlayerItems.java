package dev.startersdelight.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class PlayerItems {
    private PlayerItems() {}

    /** Uses up items, unless the player is in creative mode. */
    public static void use(ItemStack stack, int amount, Player player) {
        if (!player.getAbilities().instabuild) stack.shrink(amount);
    }
}
