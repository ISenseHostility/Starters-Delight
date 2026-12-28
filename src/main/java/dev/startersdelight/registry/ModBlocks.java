package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.block.StarterJarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(StartersDelight.MOD_ID);

    public static final DeferredBlock<StarterJarBlock> STARTER_JAR = REGISTER.registerBlock("starter_jar", StarterJarBlock::new,
            BlockBehaviour.Properties.of().strength(0.4F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<RawLoafBlock> RAW_LOAF = REGISTER.registerBlock("raw_sourdough_loaf", RawLoafBlock::new,
            loaf().mapColor(MapColor.SAND).sound(SoundType.SLIME_BLOCK));

    public static final DeferredBlock<BakedLoafBlock> SOURDOUGH_LOAF = REGISTER.registerBlock("sourdough_loaf", BakedLoafBlock::new,
            loaf().mapColor(MapColor.COLOR_ORANGE).sound(SoundType.WOOL));

    private ModBlocks() {}

    private static BlockBehaviour.Properties loaf() {
        return BlockBehaviour.Properties.of().strength(0.3F).noOcclusion().pushReaction(PushReaction.DESTROY);
    }
}
