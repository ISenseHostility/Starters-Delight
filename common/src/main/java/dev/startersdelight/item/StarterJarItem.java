package dev.startersdelight.item;

import dev.startersdelight.client.ClientProxy;
import dev.startersdelight.compat.CompatBlockItem;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

public class StarterJarItem extends CompatBlockItem {
    public StarterJarItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** A jar that keeps its contents and shows the name of the starter. */
    public static ItemStack filled(JarContents contents) {
        ItemStack stack = new ItemStack(ModItems.STARTER_JAR.get());
        fill(stack, contents);
        return stack;
    }

    public static void fill(ItemStack jar, JarContents contents) {
        ModItemData.JAR.set(jar, contents);
        contents.culture().map(Culture::name).filter(name -> !name.isEmpty()).ifPresent(name -> Mc.setCustomName(jar, name));
    }

    /** The contents as they are right now, including the time spent in the inventory. */
    @Nullable
    private static JarContents currentContents(ItemStack stack, @Nullable Level level) {
        JarContents contents = ModItemData.JAR.get(stack);
        return contents == null || level == null ? contents : contents.advance(WorldClock.now(level), false);
    }

    public static Mood mood(ItemStack stack, @Nullable Level level) {
        JarContents contents = currentContents(stack, level);
        return contents == null ? Mood.EMPTY : contents.mood(false);
    }

    @Override
    protected void addTooltip(ItemStack stack, Consumer<Component> tooltip) {
        JarContents contents = currentContents(stack, ClientProxy.level());
        if (contents == null) {
            tooltip.accept(Component.translatable("tooltip.startersdelight.jar_hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        contents.culture().ifPresent(culture -> culture.addTooltip(tooltip));
        Mood mood = contents.mood(false);
        tooltip.accept(Component.translatable("mood.startersdelight." + mood.getSerializedName())
                .withStyle(mood == Mood.SOUR ? ChatFormatting.RED : mood == Mood.HUNGRY ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
    }
}
