package dev.startersdelight.client;

import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.StarterJarBlockEntity;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.Genes;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.registry.ModItemData;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import org.jetbrains.annotations.Nullable;

/** Which color the starter of a jar, a bowl or a loaf gives to the texture. */
public final class Tints {
    public static final int WHITE = 0xFFFFFFFF;

    private Tints() {}

    public static int jarBlock(@Nullable BlockGetter level, @Nullable BlockPos pos, int tint) {
        if (level == null || pos == null || !(level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar)) return WHITE;
        return jar(jar.genes(), tint);
    }

    public static int rawLoafBlock(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        return loafGenes(level, pos).paleColor();
    }

    public static int loafBlock(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        return loafGenes(level, pos).color();
    }

    public static int jarItem(ItemStack stack, int tint) {
        JarContents contents = ModItemData.JAR.get(stack);
        return contents == null ? WHITE : jar(contents.culture().map(Culture::genes), tint);
    }

    public static int bowlItem(ItemStack stack, int tint) {
        Culture culture = ModItemData.CULTURE.get(stack);
        return tint == 1 && culture != null ? culture.genes().color() : WHITE;
    }

    public static int rawLoafItem(ItemStack stack, int tint) {
        return loafGenes(stack).paleColor();
    }

    public static int loafItem(ItemStack stack, int tint) {
        return tint == 0 ? loafGenes(stack).color() : WHITE;
    }

    /** Tint 0 is the starter itself, tint 1 the cloth on top, which only gets a hint of color. */
    private static int jar(Optional<Genes> genes, int tint) {
        return genes.map(g -> tint == 0 ? g.color() : g.paleColor()).orElse(WHITE);
    }

    private static Genes loafGenes(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof LoafBlockEntity loaf
                ? loaf.data().genes() : LoafData.DEFAULT.genes();
    }

    private static Genes loafGenes(ItemStack stack) {
        return ModItemData.LOAF.getOr(stack, LoafData.DEFAULT).genes();
    }

    /** Multiplies two ARGB colors. */
    public static int multiply(int a, int b) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) result |= (a >>> shift & 0xFF) * (b >>> shift & 0xFF) / 255 << shift;
        return result;
    }
}
