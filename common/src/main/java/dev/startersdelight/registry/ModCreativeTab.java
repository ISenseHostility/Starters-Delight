package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Maturity;
import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.culture.Strain;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeTab {
    public static final RegistryEntry<CreativeModeTab> TAB = RegistryEntry.of(Registries.CREATIVE_MODE_TAB, "main",
            () -> StartersDelight.platform().creativeTab()
                    .title(Component.translatable("itemGroup.startersdelight"))
                    .icon(() -> new ItemStack(ModItems.SOURDOUGH_LOAF.get()))
                    .displayItems((parameters, output) -> addItems(output::accept))
                    .build());

    private ModCreativeTab() {}

    private static void addItems(Consumer<ItemStack> output) {
        output.accept(new ItemStack(ModItems.FLOUR.get()));
        output.accept(new ItemStack(ModItems.STARTER_JAR.get()));
        output.accept(new ItemStack(ModItems.SCORING_STENCIL.get()));
        for (Strain strain : Strain.values()) {
            output.accept(ModItemData.JAR.on(ModItems.STARTER_JAR.get(), JarContents.starter(Culture.of(strain, 0), Optional.empty())));
        }
        for (Strain strain : Strain.values()) {
            for (Maturity maturity : new Maturity[] {Maturity.YOUNG, Maturity.HEIRLOOM}) {
                output.accept(ModItemData.CULTURE.on(ModItems.STARTER_BOWL.get(), Culture.of(strain, maturity.minDays())));
            }
        }
        for (Strain strain : Strain.values()) {
            output.accept(ModItemData.LOAF.on(ModItems.SOURDOUGH_LOAF.get(),
                    LoafData.of(strain, Maturity.YOUNG, "", ScorePattern.PRESETS[strain.ordinal()])));
        }
        for (Strain strain : Strain.values()) {
            output.accept(ModItemData.LOAF.on(ModItems.SOURDOUGH_PANCAKES.get(), LoafData.of(strain, Maturity.YOUNG, "", 0L)));
        }
        output.accept(new ItemStack(ModItems.DOUGH_BLOB_SPAWN_EGG.get()));
    }

    public static void init() {}
}
