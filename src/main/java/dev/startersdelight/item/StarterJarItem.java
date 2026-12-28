package dev.startersdelight.item;

import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public class StarterJarItem extends BlockItem {
    public StarterJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** A jar that keeps its contents and shows the name of the starter. */
    public static ItemStack filled(JarContents contents) {
        ItemStack stack = new ItemStack(ModItems.STARTER_JAR.get());
        stack.set(ModDataComponents.JAR, contents);
        contents.culture().map(Culture::name).filter(name -> !name.isEmpty())
                .ifPresent(name -> stack.set(DataComponents.CUSTOM_NAME, Component.literal(name)));
        return stack;
    }

    /** The contents as they are right now, including the time spent in the inventory. */
    @Nullable
    private static JarContents currentContents(ItemStack stack, @Nullable Level level) {
        JarContents contents = stack.get(ModDataComponents.JAR);
        return contents == null || level == null ? contents : contents.advance(WorldClock.now(level), false);
    }

    public static Mood mood(ItemStack stack, @Nullable Level level) {
        JarContents contents = currentContents(stack, level);
        return contents == null ? Mood.EMPTY : contents.mood(false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        JarContents contents = currentContents(stack, context.level());
        if (contents == null) {
            tooltip.add(Component.translatable("tooltip.startersdelight.jar_hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        contents.culture().ifPresent(culture -> culture.addTooltip(tooltip));
        Mood mood = contents.mood(false);
        tooltip.add(Component.translatable("mood.startersdelight." + mood.getSerializedName())
                .withStyle(mood == Mood.SOUR ? ChatFormatting.RED : mood == Mood.HUNGRY ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
    }
}
