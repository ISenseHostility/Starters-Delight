package dev.startersdelight.client;

import dev.startersdelight.compat.Mc;
import dev.startersdelight.item.StarterJarItem;
import dev.startersdelight.item.StencilItem;
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** The numbers that item models pick their variant by. Newer versions have item definitions for this. */
public final class ItemLooks {
    private ItemLooks() {}

    public static void register(Registrar registrar) {
        registrar.register(ModItems.STARTER_JAR.get(), Mc.id("mood"), (stack, level, entity, seed) ->
                StarterJarItem.mood(stack, entity != null ? entity.level() : ClientProxy.level()).ordinal() / 10.0F);
        registrar.register(ModItems.RAW_LOAF.get(), Mc.id("risen"), (stack, level, entity, seed) -> ModItemData.RISEN.has(stack) ? 1.0F : 0.0F);
        registrar.register(ModItems.SCORING_STENCIL.get(), Mc.id("filled"), (stack, level, entity, seed) -> StencilItem.pattern(stack) != 0L ? 1.0F : 0.0F);
    }

    public interface Registrar {
        void register(Item item, ResourceLocation property, ClampedItemPropertyFunction function);
    }
}
