package dev.startersdelight.compat;

import dev.startersdelight.block.StarterJarBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

/** Lets dispensers feed starters. */
public final class Dispensing {
    private Dispensing() {}

    public static Supplier<Item> flour() {
        return () -> {
            Item flour = new Item(Mc.itemProperties("flour"));
            DispenserBlock.registerBehavior(flour, new OptionalDispenseItemBehavior() {
                @Override
                protected ItemStack execute(BlockSource source, ItemStack stack) {
                    BlockPos front = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                    boolean jar = source.getLevel().getBlockState(front).getBlock() instanceof StarterJarBlock;
                    // It keeps flour that the starter does not want. Without a jar, it drops flour like most items.
                    setSuccess(!jar || StarterJarBlock.feed(source.getLevel(), front, stack));
                    return jar ? stack : super.execute(source, stack);
                }
            });
            return flour;
        };
    }
}
