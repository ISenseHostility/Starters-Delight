package dev.startersdelight.registry;

import com.mojang.serialization.Codec;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.ScorePattern;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents REGISTER =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, StartersDelight.MOD_ID);

    /** Contents of a picked-up starter jar. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<JarContents>> JAR = REGISTER.registerComponentType(
            "jar", b -> b.persistent(JarContents.CODEC).networkSynchronized(JarContents.STREAM_CODEC));

    /** The starter inside a bowl. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Culture>> CULTURE = REGISTER.registerComponentType(
            "culture", b -> b.persistent(Culture.CODEC).networkSynchronized(Culture.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LoafData>> LOAF = REGISTER.registerComponentType(
            "loaf", b -> b.persistent(LoafData.CODEC).networkSynchronized(LoafData.STREAM_CODEC));

    /** Marks raw loaves that have finished rising and may be baked. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> RISEN = REGISTER.registerComponentType(
            "risen", b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Pattern stored on a scoring stencil. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> STENCIL = REGISTER.registerComponentType(
            "stencil", b -> b.persistent(Codec.LONG).networkSynchronized(ScorePattern.STREAM_CODEC));

    private ModDataComponents() {}
}
