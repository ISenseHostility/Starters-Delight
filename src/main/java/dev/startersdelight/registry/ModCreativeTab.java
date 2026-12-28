package dev.startersdelight.registry;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Maturity;
import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.culture.Strain;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTab {
    public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StartersDelight.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = REGISTER.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.startersdelight"))
            .icon(() -> new ItemStack(ModItems.SOURDOUGH_LOAF.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.FLOUR.get());
                output.accept(ModItems.STARTER_JAR.get());
                output.accept(ModItems.SCORING_STENCIL.get());
                for (Strain strain : Strain.values()) {
                    ItemStack jar = new ItemStack(ModItems.STARTER_JAR.get());
                    jar.set(ModDataComponents.JAR, JarContents.starter(Culture.of(strain, 0), Optional.empty()));
                    output.accept(jar);
                }
                for (Strain strain : Strain.values()) {
                    for (Maturity maturity : new Maturity[] {Maturity.YOUNG, Maturity.HEIRLOOM}) {
                        ItemStack bowl = new ItemStack(ModItems.STARTER_BOWL.get());
                        bowl.set(ModDataComponents.CULTURE, Culture.of(strain, maturity.minDays()));
                        output.accept(bowl);
                    }
                }
                for (Strain strain : Strain.values()) {
                    ItemStack loaf = new ItemStack(ModItems.SOURDOUGH_LOAF.get());
                    loaf.set(ModDataComponents.LOAF, LoafData.of(strain, Maturity.YOUNG, "", ScorePattern.PRESETS[strain.ordinal()]));
                    output.accept(loaf);
                }
                output.accept(ModItems.DOUGH_BLOB_SPAWN_EGG.get());
            })
            .build());

    private ModCreativeTab() {}
}
