package dev.startersdelight.client;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.StarterJarBlockEntity;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Strain;
import dev.startersdelight.item.PatternTooltip;
import dev.startersdelight.item.StarterJarItem;
import dev.startersdelight.item.StencilItem;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModDataComponents;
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
    private static final int OPAQUE = 0xFF000000;

    public StartersDelightClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(StartersDelightClient::setup);
        modBus.addListener(StartersDelightClient::registerRenderers);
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
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> jarColor(level, pos, tint), ModBlocks.STARTER_JAR.get());
        event.register((state, level, pos, tint) -> OPAQUE | loafStrain(level, pos).paleColor(), ModBlocks.RAW_LOAF.get());
        event.register((state, level, pos, tint) -> opaque(loafStrain(level, pos)), ModBlocks.SOURDOUGH_LOAF.get());
    }

    private static int jarColor(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tint) {
        if (level == null || pos == null || !(level.getBlockEntity(pos) instanceof StarterJarBlockEntity jar)) return WHITE;
        return jarColor(jar.strain(), tint);
    }

    /** Tint 0 is the starter itself, tint 1 the cloth on top, which only gets a hint of color. */
    private static int jarColor(Optional<Strain> strain, int tint) {
        return strain.map(s -> OPAQUE | (tint == 0 ? s.color() : s.paleColor())).orElse(WHITE);
    }

    private static Strain loafStrain(@Nullable BlockAndTintGetter level, @Nullable BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof LoafBlockEntity loaf
                ? loaf.data().strain() : Strain.MEADOW;
    }

    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            JarContents contents = stack.get(ModDataComponents.JAR);
            return contents == null ? WHITE : jarColor(contents.culture().map(Culture::strain), tint);
        }, ModItems.STARTER_JAR.get());
        event.register((stack, tint) -> {
            Culture culture = stack.get(ModDataComponents.CULTURE);
            return tint == 1 && culture != null ? opaque(culture.strain()) : WHITE;
        }, ModItems.STARTER_BOWL.get());
        event.register((stack, tint) -> OPAQUE | loafStrain(stack).paleColor(), ModItems.RAW_LOAF.get());
        event.register((stack, tint) -> tint == 0 ? opaque(loafStrain(stack)) : WHITE,
                ModItems.SOURDOUGH_LOAF.get(), ModItems.SOURDOUGH_SLICE.get());
    }

    private static Strain loafStrain(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.LOAF, LoafData.DEFAULT).strain();
    }

    private static int opaque(Strain strain) {
        return OPAQUE | strain.color();
    }

    private static void registerTooltips(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(PatternTooltip.class, ClientPatternTooltip::new);
    }
}
