package dev.startersdelight.client;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.StarterJarBlockEntity;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.Genes;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.item.PatternTooltip;
import dev.startersdelight.item.StarterJarItem;
import dev.startersdelight.item.StencilItem;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItems;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.jetbrains.annotations.Nullable;

@Mod(value = StartersDelight.MOD_ID, dist = Dist.CLIENT)
public class StartersDelightClient {
    private static final int WHITE = 0xFFFFFFFF;

    public StartersDelightClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(StartersDelightClient::setup);
        modBus.addListener(StartersDelightClient::registerRenderers);
        modBus.addListener(StartersDelightClient::registerModels);
        modBus.addListener(StartersDelightClient::registerBlockColors);
        modBus.addListener(StartersDelightClient::registerItemColors);
        modBus.addListener(StartersDelightClient::registerTooltips);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(ModItems.STARTER_JAR.get(), StartersDelight.id("mood"), (stack, level, entity, seed) -> {
                Level world = entity != null ? entity.level() : Minecraft.getInstance().level;
                return StarterJarItem.mood(stack, world).ordinal() / 10.0F;
            });
            ItemProperties.register(ModItems.RAW_LOAF.get(), StartersDelight.id("risen"),
                    (stack, level, entity, seed) -> stack.has(ModDataComponents.RISEN) ? 1.0F : 0.0F);
            ItemProperties.register(ModItems.SCORING_STENCIL.get(), StartersDelight.id("filled"),
                    (stack, level, entity, seed) -> StencilItem.pattern(stack) != 0L ? 1.0F : 0.0F);
        });
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.LOAF.get(), LoafRenderer::new);
        event.registerEntityRenderer(ModEntities.DOUGH_BLOB.get(), DoughBlobRenderer::new);
    }

    private static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(DoughBlobModel.LAYER, DoughBlobModel::createLayer);
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> jarColor(level, pos, tint), ModBlocks.STARTER_JAR.get());
        event.register((state, level, pos, tint) -> loafGenes(level, pos).paleColor(), ModBlocks.RAW_LOAF.get());
        event.register((state, level, pos, tint) -> loafGenes(level, pos).color(), ModBlocks.SOURDOUGH_LOAF.get());
    }

    private static int jarColor(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tint) {
        if (level == null || pos == null || !(level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar)) return WHITE;
        return jarColor(jar.genes(), tint);
    }

    /** Tint 0 is the starter itself, tint 1 the cloth on top, which only gets a hint of color. */
    private static int jarColor(Optional<Genes> genes, int tint) {
        return genes.map(g -> tint == 0 ? g.color() : g.paleColor()).orElse(WHITE);
    }

    private static Genes loafGenes(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof LoafBlockEntity loaf
                ? loaf.data().genes() : LoafData.DEFAULT.genes();
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            JarContents contents = stack.get(ModDataComponents.JAR);
            return contents == null ? WHITE : jarColor(contents.culture().map(Culture::genes), tint);
        }, ModItems.STARTER_JAR.get());
        event.register((stack, tint) -> {
            Culture culture = stack.get(ModDataComponents.CULTURE);
            return tint == 1 && culture != null ? culture.genes().color() : WHITE;
        }, ModItems.STARTER_BOWL.get());
        event.register((stack, tint) -> loafGenes(stack).paleColor(), ModItems.RAW_LOAF.get());
        event.register((stack, tint) -> tint == 0 ? loafGenes(stack).color() : WHITE,
                ModItems.SOURDOUGH_LOAF.get(), ModItems.SOURDOUGH_SLICE.get());
    }

    private static Genes loafGenes(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.LOAF, LoafData.DEFAULT).genes();
    }

    private static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(PatternTooltip.class, ClientPatternTooltip::new);
    }
}
