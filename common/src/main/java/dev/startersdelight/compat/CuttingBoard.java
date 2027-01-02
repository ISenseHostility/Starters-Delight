package dev.startersdelight.compat;

import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Slices loaves on the Cutting Board of Farmer's Delight. Not one of its own recipes, because those always have the same
 * result, and slices have to remember their starter. This mod knows nothing about Farmer's Delight when it is built, so
 * it asks the board by name.
 */
public final class CuttingBoard {
    private static final String ID = "farmersdelight:cutting_board";

    private CuttingBoard() {}

    /** Called before a block gets to know that a player uses it. Returns true if a loaf was sliced, and nothing else should happen. */
    public static boolean slice(Player player, Level level, InteractionHand hand, BlockPos pos) {
        // Farmer's Delight only looks at the main hand as well
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.isSecondaryUseActive()) return false;
        if (!player.getItemInHand(hand).is(ModTags.CARVING_TOOLS)) return false;
        if (!ID.equals(String.valueOf(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock())))) return false;
        BlockEntity board = level.getBlockEntity(pos);
        if (board == null || !level.mayInteract(player, pos)) return false;
        ItemStack stored = ask(board, "getStoredItem");
        if (stored == null || !stored.is(ModItems.SOURDOUGH_LOAF.get())) return false;
        if (level.isClientSide()) return true;

        // Newer boards hold a whole stack. Like with other food, every cut takes one.
        ItemStack loaves = ask(board, "removeItem");
        if (loaves == null || loaves.isEmpty()) return false;
        ItemStack slices = ModItemData.LOAF.on(ModItems.SOURDOUGH_SLICE.get(), ModItemData.LOAF.getOr(loaves, LoafData.DEFAULT).withPattern(0L));
        slices.setCount(BakedLoafBlock.SLICES);
        loaves.shrink(1);
        if (!loaves.isEmpty()) putBack(board, loaves);

        Block.popResource(level, pos, slices);
        level.playSound(null, pos, Mc.sound("block.wool.break"), SoundSource.BLOCKS, 0.8F, 0.8F);
        Mc.damageHeldItem(player, hand);
        return true;
    }

    @Nullable
    private static ItemStack ask(BlockEntity board, String method) {
        try {
            return board.getClass().getMethod(method).invoke(board) instanceof ItemStack stack ? stack : null;
        } catch (ReflectiveOperationException e) {
            return null; // A version of Farmer's Delight that works differently. Then its board just does not slice loaves.
        }
    }

    private static void putBack(BlockEntity board, ItemStack loaves) {
        ItemStack left = loaves;
        try {
            if (board.getClass().getMethod("addItem", ItemStack.class).invoke(board, loaves.copy()) instanceof ItemStack rest) left = rest;
        } catch (ReflectiveOperationException e) {
            // Dropped below
        }
        if (!left.isEmpty()) Block.popResource(board.getLevel(), board.getBlockPos(), left);
    }
}
