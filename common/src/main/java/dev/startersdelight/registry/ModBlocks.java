package dev.startersdelight.registry;

import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.block.StarterJarBlock;
import dev.startersdelight.compat.BlockSound;
import dev.startersdelight.compat.Mc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class ModBlocks {
    public static final RegistryEntry<StarterJarBlock> STARTER_JAR = RegistryEntry.of(Registries.BLOCK, "starter_jar",
            () -> new StarterJarBlock(properties("starter_jar", 0.4F, BlockSound.GLASS).forceSolidOn())); // or lava flows in and destroys it
    public static final RegistryEntry<RawLoafBlock> RAW_LOAF = RegistryEntry.of(Registries.BLOCK, "raw_sourdough_loaf",
            () -> new RawLoafBlock(properties("raw_sourdough_loaf", 0.3F, BlockSound.SLIME).mapColor(MapColor.SAND)));
    public static final RegistryEntry<BakedLoafBlock> SOURDOUGH_LOAF = RegistryEntry.of(Registries.BLOCK, "sourdough_loaf",
            () -> new BakedLoafBlock(properties("sourdough_loaf", 0.3F, BlockSound.WOOL).mapColor(MapColor.COLOR_ORANGE)));

    private ModBlocks() {}

    private static BlockBehaviour.Properties properties(String name, float strength, BlockSound sound) {
        return Mc.blockProperties(name, sound).strength(strength).noOcclusion();
    }

    public static void init() {}
}
