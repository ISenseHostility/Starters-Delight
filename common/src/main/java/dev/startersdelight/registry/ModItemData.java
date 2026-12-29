package dev.startersdelight.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.startersdelight.compat.ItemData;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import net.minecraft.util.Unit;

/** What item stacks of this mod remember. */
public final class ModItemData {
    /** Contents of a picked-up starter jar. */
    public static final ItemData<JarContents> JAR = ItemData.create("jar", JarContents.CODEC);
    /** The starter inside a bowl. */
    public static final ItemData<Culture> CULTURE = ItemData.create("culture", Culture.CODEC);
    /** Name of the player who filled a bowl, so the starter remembers it when somebody else uses the scoop. */
    public static final ItemData<String> SCOOPED_BY = ItemData.create("scooped_by", Codec.STRING);
    public static final ItemData<LoafData> LOAF = ItemData.create("loaf", LoafData.CODEC);
    /** Marks raw loaves that have finished rising and may be baked. */
    public static final ItemData<Unit> RISEN = ItemData.create("risen", MapCodec.unit(Unit.INSTANCE).codec());
    /** Pattern stored on a scoring stencil. */
    public static final ItemData<Long> STENCIL = ItemData.create("stencil", Codec.LONG);

    private ModItemData() {}

    public static void init() {}
}
