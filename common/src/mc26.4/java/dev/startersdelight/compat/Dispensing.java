package dev.startersdelight.compat;

import com.mojang.serialization.MapCodec;
import dev.startersdelight.block.StarterJarBlock;
import dev.startersdelight.registry.RegistryEntry;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

/** Lets dispensers feed starters. What they do with an item is a data pack file since Minecraft 26.4: dispense_behavior/flour.json. */
public final class Dispensing {
    private static final ResourceKey<List<DispenseBehavior>> FLOUR = ResourceKey.create(Registries.DISPENSE_BEHAVIOR, Mc.id("flour"));
    private static final MapCodec<FeedStarter> FEED_STARTER = MapCodec.unit(new FeedStarter());

    static {
        RegistryEntry.of(Registries.DISPENSE_BEHAVIOR_TYPE, "feed_starter", () -> FEED_STARTER);
    }

    private Dispensing() {}

    /** Asked for before anything is registered, so the entry above is there in time. */
    public static Supplier<Item> flour() {
        return () -> new Item(Mc.itemProperties("flour").dispensed(FLOUR));
    }

    private static final class FeedStarter implements DispenseBehavior {
        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            BlockPos front = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            // Without a jar, the next behavior in the file gets its turn
            if (!(source.level().getBlockState(front).getBlock() instanceof StarterJarBlock)) return DispenseResult.failure();
            // It keeps flour that the starter does not want
            return StarterJarBlock.feed(source.level(), front, stack) ? DispenseResult.success(stack) : DispenseResult.stoppingFailure();
        }

        @Override
        public MapCodec<FeedStarter> codec() {
            return FEED_STARTER;
        }
    }
}
