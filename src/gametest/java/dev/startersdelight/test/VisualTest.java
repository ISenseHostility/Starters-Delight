package dev.startersdelight.test;

import com.mojang.logging.LogUtils;
import dev.startersdelight.Config;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.block.LoafBlock;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.block.StarterJarBlock;
import dev.startersdelight.block.StarterJarBlockEntity;
import dev.startersdelight.client.ScoringScreen;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.Genes;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Maturity;
import dev.startersdelight.culture.Mutation;
import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.culture.Strain;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.entity.DoughBlob;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModEntities;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModMobEffects;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Plays through the mod in a throwaway singleplayer world: from an empty jar to eaten bread, with the same clicks a
 * player makes. Saves screenshots to run-visual/screenshots and prints one line per step.
 */
final class VisualTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = -59;
    private static final BlockPos JAR = new BlockPos(1, Y, 11);
    private static final BlockPos LAVA = new BlockPos(6, Y - 1, 6);
    private static final BlockPos GIFT = new BlockPos(0, Y, 12);
    private static final BlockPos LOAF = new BlockPos(0, Y, 11);
    private static final BlockPos FURNACE = new BlockPos(-1, Y, 11);
    private static final BlockPos STOVE = new BlockPos(-2, Y, 11);
    private static final BlockPos SECOND_LOAF = new BlockPos(2, Y, 11);
    private static final LoafData STOVE_LOAF = LoafData.of(Strain.EMBER, Maturity.HEIRLOOM, "Cinder", ScorePattern.PRESETS[3]);

    /** Runs its action after some client ticks, once it is ready. */
    private record Step(int waitTicks, BooleanSupplier ready, String name, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static int wait;
    private static long waitingSince;
    private static int failures;
    private static boolean started;

    private VisualTest() {}

    static void start() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        if (!started) {
            if (!(mc.screen instanceof TitleScreen) || mc.getOverlay() != null) return;
            started = true;
            LevelSettings settings = new LevelSettings("visualtest", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                    new GameRules(), WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel("visualtest-" + System.currentTimeMillis(), settings, new WorldOptions(1L, false, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                    mc.screen);
            step(40, "build scene", () -> server(VisualTest::buildScene));
            if (System.getProperty("startersdelight.visualtest").equals("baking")) planBaking(mc);
            else planStarters(mc);
            step(20, "finish", () -> {
                LOGGER.info("[visualtest] FINISHED with {} failures", failures);
                mc.stop();
            });
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || STEPS.isEmpty()) return;
        if (wait++ == 0) waitingSince = mc.getSingleplayerServer().overworld().getGameTime();
        if (wait < STEPS.peek().waitTicks || !STEPS.peek().ready.getAsBoolean()) return;
        wait = 0;
        Step step = STEPS.poll();
        try {
            step.action.run();
            LOGGER.info("[visualtest] done: {}", step.name);
        } catch (Throwable t) {
            failures++;
            LOGGER.error("[visualtest] FAILED: {}", step.name, t);
        }
    }

    /** From a scoop of starter to eaten bread. */
    private static void planBaking(Minecraft mc) {
        look(0.5, Y + 1.3, 1.6, 0, 52);
        step(20, "screenshot loaves", () -> shot(mc, "2_loaves"));
        step(5, "clear the scene", () -> server((level, player) -> {
            // The jars would all turn into blobs when time passes.
            for (int x = -5; x <= 4; x++) level.removeBlock(new BlockPos(x, Y, 4), false);
            blobs(level).forEach(DoughBlob::discard);
            level.getServer().tickRateManager().setTickRate(60);
        }));

        look(0.5, Y + 0.2, 9.2, 0, 25);
        step(5, "survival", () -> server((level, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(10);
            for (BlockPos pos : List.of(JAR, LOAF, FURNACE, STOVE, SECOND_LOAF)) level.setBlockAndUpdate(pos.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(STOVE, vectorwing.farmersdelight.common.registry.ModBlocks.STOVE.get().defaultBlockState()
                    .setValue(BlockStateProperties.LIT, true));
        }));
        // Baking on a stove takes 30 seconds, so start now and look again at the end.
        useWith("flat loaf on stove", raw(STOVE_LOAF, false), STOVE);
        // The stove does not cook it, so it is put down on top instead, where the heat helps it rise.
        expect("a flat loaf goes on top of the stove", (level, player) -> level.getBlockState(STOVE.above()).is(ModBlocks.RAW_LOAF.get()));
        step(5, "clear the stove", () -> server((level, player) -> level.removeBlock(STOVE.above(), false)));
        useWith("risen loaf on stove", raw(STOVE_LOAF, true), STOVE);
        expect("stove takes a risen loaf", (level, player) -> player.getMainHandItem().isEmpty() && level.isEmptyBlock(STOVE.above()));
        step(5, "craft dough", () -> server((level, player) -> {
            ItemStack scoop = new ItemStack(ModItems.STARTER_BOWL.get());
            scoop.set(ModDataComponents.CULTURE, Culture.of(Strain.MEADOW, 0).withName("Bubbles"));
            Item dough = vectorwing.farmersdelight.common.registry.ModItems.WHEAT_DOUGH.get();
            CraftingInput grid = CraftingInput.of(2, 1, List.of(scoop, new ItemStack(dough)));
            ItemStack loaf = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).orElseThrow().value()
                    .assemble(grid, level.registryAccess());
            check(loaf.is(ModItems.RAW_LOAF.get()) && loaf.get(ModDataComponents.LOAF).starterName().equals("Bubbles"), "crafted " + loaf);
            player.setItemInHand(InteractionHand.MAIN_HAND, loaf);
        }));
        step(5, "place loaf", () -> click(mc, LOAF.below()));
        passTime("let it rise", Config.riseTicks());
        expect("loaf has risen", (level, player) -> RawLoafBlock.isRisen(level.getBlockState(LOAF)));
        passTime("morning", 12000);
        useWith("click with knife", new ItemStack(vectorwing.farmersdelight.common.registry.ModItems.IRON_KNIFE.get()), LOAF);
        step(10, "draw", () -> {
            ScoringScreen screen = (ScoringScreen) mc.screen;
            button(screen, "screen.startersdelight.preset").onPress();
            button(screen, "screen.startersdelight.preset").onPress();
        });
        step(5, "screenshot carving", () -> shot(mc, "4_carving"));
        step(5, "carve", () -> button((ScoringScreen) mc.screen, "screen.startersdelight.carve").onPress());
        expect("loaf is carved", (level, player) -> level.getBlockEntity(LOAF) instanceof LoafBlockEntity loaf
                && loaf.data().pattern() == ScorePattern.PRESETS[1] && player.getMainHandItem().getDamageValue() == 1);
        step(5, "pick up and bake", () -> server((level, player) -> {
            BlockState state = level.getBlockState(LOAF);
            ItemStack loaf = Block.getDrops(state, level, LOAF, level.getBlockEntity(LOAF)).getFirst();
            level.removeBlock(LOAF, false);
            level.setBlockAndUpdate(FURNACE, Blocks.FURNACE.defaultBlockState());
            FurnaceBlockEntity furnace = (FurnaceBlockEntity) level.getBlockEntity(FURNACE);
            furnace.setItem(0, loaf);
            furnace.setItem(1, new ItemStack(Items.COAL));
        }));
        waitFor("wait for the furnace", 300, (level, player) -> !((FurnaceBlockEntity) level.getBlockEntity(FURNACE)).getItem(2).isEmpty());
        step(5, "take bread out", () -> server((level, player) -> {
            ItemStack bread = ((FurnaceBlockEntity) level.getBlockEntity(FURNACE)).getItem(2);
            check(bread.is(ModItems.SOURDOUGH_LOAF.get()), "furnace made " + bread);
            LoafData data = bread.get(ModDataComponents.LOAF);
            check(data.pattern() == ScorePattern.PRESETS[1] && data.starterName().equals("Bubbles"), "bread forgot its past: " + data);
            player.setItemInHand(InteractionHand.MAIN_HAND, bread.copy());
        }));
        step(5, "place bread", () -> click(mc, LOAF.below()));
        // Peaceful difficulty has filled the hunger bar again by now.
        step(5, "get hungry", () -> server((level, player) -> player.getFoodData().setFoodLevel(8)));
        useWith("eat a slice", ItemStack.EMPTY, LOAF);
        expect("one slice eaten", (level, player) -> level.getBlockState(LOAF).getValue(BakedLoafBlock.EATEN) == 1
                && player.getFoodData().getFoodLevel() >= 12
                && player.hasEffect(vectorwing.farmersdelight.common.registry.ModEffects.NOURISHMENT));
        step(10, "screenshot kitchen", () -> shot(mc, "5_kitchen"));

        useWith("place a second loaf", raw(LoafData.DEFAULT, true), SECOND_LOAF.below());
        useWith("copy with stencil", new ItemStack(ModItems.SCORING_STENCIL.get()), LOAF);
        step(5, "carve with stencil", () -> click(mc, SECOND_LOAF));
        expect("stencil copied the pattern", (level, player) ->
                ((LoafBlockEntity) level.getBlockEntity(SECOND_LOAF)).data().pattern() == ScorePattern.PRESETS[1]);
        useWith("cut a slice", new ItemStack(vectorwing.farmersdelight.common.registry.ModItems.IRON_KNIFE.get()), LOAF);
        expect("slice dropped", (level, player) -> level.getBlockState(LOAF).getValue(BakedLoafBlock.EATEN) == 2
                && find(level, player, ModItems.SOURDOUGH_SLICE.get()).get(ModDataComponents.LOAF).starterName().equals("Bubbles"));
        expect("a cut loaf breaks into slices", (level, player) -> {
            var drops = Block.getDrops(level.getBlockState(LOAF), level, LOAF, level.getBlockEntity(LOAF));
            return drops.size() == 1 && drops.getFirst().getCount() == 2
                    && ItemStack.isSameItemSameComponents(drops.getFirst(), find(level, player, ModItems.SOURDOUGH_SLICE.get()));
        });

        step(5, "eat other strains", () -> server((level, player) -> {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1000, 1));
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1000));
            for (Strain strain : List.of(Strain.EMBER, Strain.FROST, Strain.BOG)) {
                ItemStack slice = new ItemStack(ModItems.SOURDOUGH_SLICE.get());
                slice.set(ModDataComponents.LOAF, LoafData.of(strain, Maturity.HEIRLOOM, "", 0L));
                slice.finishUsingItem(level, player);
            }
            check(player.getEffect(MobEffects.FIRE_RESISTANCE).getDuration() == 480, "ember");
            check(player.getEffect(MobEffects.WEAKNESS).getDuration() == 400 && player.getEffect(MobEffects.WEAKNESS).getAmplifier() == 1, "bog");
            check(player.getEffect(MobEffects.DIG_SPEED).getDuration() == 1000, "bog must leave good effects alone");
            player.setTicksFrozen(100);
        }));
        expect("frostproof thaws", (level, player) -> player.getTicksFrozen() == 0);

        step(5, "eat mixed bread", () -> server((level, player) -> {
            player.removeAllEffects();
            ItemStack slice = new ItemStack(ModItems.SOURDOUGH_SLICE.get());
            slice.set(ModDataComponents.LOAF, new LoafData(new Genes(Strain.FROST, Optional.of(Strain.EMBER), Optional.of(Mutation.POTENT)), Maturity.HEIRLOOM, "", 0L));
            slice.finishUsingItem(level, player);
            // 480 ticks from a pure ember heirloom, half of it as second strain, half as much again from the mutation.
            check(player.getEffect(MobEffects.FIRE_RESISTANCE).getDuration() == 360, "second strain: " + player.getActiveEffects());
            check(player.hasEffect(ModMobEffects.FROSTPROOF), "main strain");
        }));
        waitFor("wait for the stove", 700, (level, player) -> !level.getEntitiesOfClass(ItemEntity.class,
                new AABB(STOVE).inflate(4), item -> item.getItem().is(ModItems.SOURDOUGH_LOAF.get())).isEmpty());
        expect("stove baked the loaf", (level, player) -> STOVE_LOAF.equals(find(level, player, ModItems.SOURDOUGH_LOAF.get()).get(ModDataComponents.LOAF)));

        step(5, "inventory", () -> server((level, player) -> {
            level.setDayTime(6000);
            player.getInventory().clearContent();
            ItemStack bread = new ItemStack(ModItems.SOURDOUGH_LOAF.get(), 3);
            bread.set(ModDataComponents.LOAF, LoafData.of(Strain.BOG, Maturity.HEIRLOOM, "Swampy", ScorePattern.PRESETS[3]));
            player.getInventory().setItem(9, bread);
        }));
        step(5, "open inventory", () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, "hover bread", () -> hover(mc, 0));
        step(10, "screenshot bread tooltip", () -> shot(mc, "7_bread_tooltip"));
    }

    /** The life of a starter: catching, naming, sharing, moving, sleeping, souring, merging and running away. */
    private static void planStarters(Minecraft mc) {
        step(60, "screenshot jars", () -> shot(mc, "1_jars"));
        step(5, "build blob scene", () -> server(VisualTest::buildBlobs));
        look(0.5, Y + 0.3, 0.6, 0, 12);
        step(30, "screenshot blobs", () -> shot(mc, "3_blobs"));
        step(5, "clear the scene", () -> server((level, player) -> {
            // The jars would all turn into blobs when time passes.
            for (int x = -5; x <= 4; x++) level.removeBlock(new BlockPos(x, Y, 4), false);
            blobs(level).forEach(DoughBlob::discard);
            level.getServer().tickRateManager().setTickRate(60);
        }));

        look(0.5, Y + 0.2, 9.2, 0, 25);
        step(5, "survival", () -> server((level, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(10);
            for (BlockPos pos : List.of(JAR, LOAF, FURNACE, STOVE, SECOND_LOAF)) level.setBlockAndUpdate(pos.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            level.setBlockAndUpdate(STOVE, vectorwing.farmersdelight.common.registry.ModBlocks.STOVE.get().defaultBlockState()
                    .setValue(BlockStateProperties.LIT, true));
        }));
        useWith("place jar", new ItemStack(ModItems.STARTER_JAR.get()), JAR.below());
        useWith("pour water", PotionContents.createItemStack(Items.POTION, Potions.WATER), JAR);
        useWith("add flour", new ItemStack(ModItems.FLOUR.get(), 4), JAR);
        expect("jar holds batter", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.BATTER);
        passTime("wait for yeast", Config.catchTicks());
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Bubbles"));
        useWith("name it", tag, JAR);
        expect("starter is happy and named", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.HAPPY
                && culture(level).name().equals("Bubbles") && culture(level).genes().main() == Strain.MEADOW);
        useWith("take a scoop", new ItemStack(Items.BOWL), JAR);
        expect("the scoop knows its starter", (level, player) -> player.getMainHandItem().get(ModDataComponents.CULTURE).name().equals("Bubbles")
                && player.getMainHandItem().get(ModDataComponents.SCOOPED_BY).equals(player.getGameProfile().getName()));
        step(5, "break the jar", () -> server((level, player) -> {
            level.destroyBlock(JAR, true, player);
            ItemStack dropped = find(level, player, ModItems.STARTER_JAR.get()).copy();
            level.getEntitiesOfClass(ItemEntity.class, new AABB(JAR).inflate(3)).forEach(ItemEntity::discard);
            check(dropped.getHoverName().getString().equals("Bubbles"), "dropped " + dropped);
            player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        }));
        step(5, "put the jar back", () -> click(mc, JAR.below()));
        expect("the starter survived the move", (level, player) -> culture(level).name().equals("Bubbles")
                && culture(level).lineage().origin().isPresent() && level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.HAPPY);
        step(5, "put ice next to it", () -> server((level, player) -> level.setBlockAndUpdate(JAR.south(), Blocks.PACKED_ICE.defaultBlockState())));
        passTime("a long journey", 200L * Config.TICKS_PER_DAY);
        expect("it slept on ice", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.ASLEEP && culture(level).days() < 5);
        step(5, "take the ice away", () -> server((level, player) -> level.setBlockAndUpdate(JAR.south(), Blocks.AIR.defaultBlockState())));
        passTime("neglect it", Config.sourTicks());
        expect("it went sour", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.SOUR);
        useWith("two flour", new ItemStack(ModItems.FLOUR.get(), 2), JAR);
        expect("two flour are not enough", (level, player) -> player.getMainHandItem().getCount() == 2);
        useWith("three flour", new ItemStack(ModItems.FLOUR.get(), 3), JAR);
        expect("it recovered", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.HAPPY);
        planMerging(mc);
        planBlob(mc);
        expect("biomes give the right strain", (level, player) -> {
            var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
            return Strain.forBiome(biomes.getHolderOrThrow(Biomes.SWAMP)) == Strain.BOG
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.MANGROVE_SWAMP)) == Strain.BOG
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.JAGGED_PEAKS)) == Strain.FROST
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.SNOWY_TAIGA)) == Strain.FROST
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.BASALT_DELTAS)) == Strain.EMBER
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.DESERT)) == Strain.MEADOW;
        });
        step(5, "inventory", () -> server((level, player) -> {
            level.setDayTime(6000);
            player.getInventory().clearContent();
            ItemStack jar = new ItemStack(ModItems.STARTER_JAR.get());
            jar.applyComponents(level.getBlockEntity(JAR).collectComponents());
            player.getInventory().setItem(9, jar);
            int slot = 11;
            for (Item item : new Item[] {ModItems.FLOUR.get(), ModItems.SCORING_STENCIL.get(), ModItems.RAW_LOAF.get()}) {
                player.getInventory().setItem(slot++, new ItemStack(item));
            }
            Culture child = culture(level).withGenes(culture(level).genes().withMutation(Mutation.LIVELY)).withGiftFrom("Alex");
            for (Strain strain : Strain.values()) {
                ItemStack bowl = new ItemStack(ModItems.STARTER_BOWL.get());
                bowl.set(ModDataComponents.CULTURE, strain == Strain.MEADOW ? child : Culture.of(strain, 8));
                player.getInventory().setItem(slot, bowl);
                ItemStack slice = new ItemStack(ModItems.SOURDOUGH_SLICE.get());
                slice.set(ModDataComponents.LOAF, LoafData.of(strain, Maturity.OLD, "", 0L));
                player.getInventory().setItem(slot++ + 9, slice);
            }
        }));
        step(5, "open inventory", () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, "hover jar", () -> hover(mc, 0));
        step(10, "screenshot jar tooltip", () -> shot(mc, "6_jar_tooltip"));
        step(5, "hover bowl", () -> hover(mc, 5));
        step(10, "screenshot bowl tooltip", () -> shot(mc, "8_bowl_tooltip"));
    }

    private static void planMerging(Minecraft mc) {
        useWith("offer a scoop", frosty(), JAR);
        expect("merging asks first", (level, player) -> culture(level).genes().second().isEmpty()
                && player.getMainHandItem().is(ModItems.STARTER_BOWL.get()));
        step(5, "confirm", () -> click(mc, JAR));
        expect("two starters became one", (level, player) -> {
            Culture child = culture(level);
            return child.genes().main() == Strain.MEADOW && child.genes().second().equals(Optional.of(Strain.FROST)) && child.name().equals("Bubbles")
                    && child.lineage().parents().size() == 2 && child.days() >= 10 && child.days() < 20
                    && player.getMainHandItem().is(Items.BOWL) && isDone(level, player, "merged_starters");
        });
        useWith("offer the same scoop again", frosty(), JAR);
        step(5, "try to confirm", () -> click(mc, JAR));
        expect("nothing new to learn", (level, player) -> player.getMainHandItem().is(ModItems.STARTER_BOWL.get()));
        step(5, "batter for a gift", () -> server((level, player) -> {
            level.setBlockAndUpdate(GIFT, ModBlocks.STARTER_JAR.get().defaultBlockState());
            ((StarterJarBlockEntity) level.getBlockEntity(GIFT)).setContents(JarContents.batter(WorldClock.now(level), "Steve"));
        }));
        step(5, "use the gift", () -> click(mc, GIFT));
        expect("a gift is remembered", (level, player) -> {
            Culture gift = ((StarterJarBlockEntity) level.getBlockEntity(GIFT)).contents().culture().orElseThrow();
            level.removeBlock(GIFT, false);
            return gift.lineage().giftFrom().equals("Alex") && gift.name().equals("Frosty");
        });
    }

    private static void planBlob(Minecraft mc) {
        List<BlockPos> walls = List.of(JAR.above(), JAR.north(), JAR.east(), JAR.south(), JAR.west());
        step(5, "close the lid", () -> server((level, player) -> {
            StarterJarBlockEntity jar = (StarterJarBlockEntity) level.getBlockEntity(JAR);
            // A mutation from the merge would change the deadlines.
            Culture plain = culture(level).withGenes(new Genes(Strain.MEADOW, Optional.of(Strain.FROST), Optional.empty()));
            jar.setContents(JarContents.starter(plain, Optional.of(WorldClock.now(level))));
            for (BlockPos wall : walls) level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        }));
        passTime("neglect it for too long", Config.escapeTicks());
        expect("no room, no escape", (level, player) -> blobs(level).isEmpty() && level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.SOUR);
        step(5, "open the lid", () -> server((level, player) -> walls.forEach(wall -> level.removeBlock(wall, false))));
        waitFor("wait for it", 25);
        expect("it climbed out", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.EMPTY
                && blob(level).culture().name().equals("Bubbles") && !blob(level).isCalm() && blob(level).size() == 2);

        step(5, "drop some wheat", () -> server((level, player) -> {
            blob(level).teleportTo(3.5, Y, 8.5);
            ItemEntity wheat = new ItemEntity(level, 7.5, Y, 7.5, new ItemStack(Items.WHEAT));
            wheat.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(wheat);
        }));
        waitFor("let it hop there", 400, (level, player) -> blob(level).size() == 3);
        expect("it ate from the floor", (level, player) -> {
            LOGGER.info("[visualtest] blob is at {} with size {}", blob(level).position(), blob(level).size());
            return blob(level).size() == 3 && level.getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.containing(7.5, Y, 7.5)).inflate(5),
                    item -> item.getItem().is(Items.WHEAT)).isEmpty();
        });
        step(5, "hold still", () -> server((level, player) -> {
            blob(level).setNoAi(true);
            blob(level).teleportTo(0.5, Y, 7.6);
        }));
        interactWith(mc, "catch it too early", new ItemStack(ModItems.STARTER_JAR.get()));
        expect("it is too wild", (level, player) -> blobs(level).size() == 1 && !player.getMainHandItem().has(ModDataComponents.JAR));
        interactWith(mc, "feed it", new ItemStack(ModItems.FLOUR.get(), 3));
        step(5, "feed it again", () -> interact(mc));
        expect("it calmed down", (level, player) -> blob(level).isCalm() && blob(level).size() == 4 && player.getMainHandItem().getCount() == 1);
        expect("it survives saving and loading", (level, player) -> {
            var tag = blob(level).saveWithoutId(new net.minecraft.nbt.CompoundTag());
            DoughBlob copy = ModEntities.DOUGH_BLOB.get().create(level);
            copy.load(tag);
            return copy.culture().equals(blob(level).culture()) && copy.size() == 4 && copy.isCalm()
                    && copy.color() == blob(level).color() && copy.getBbWidth() == blob(level).getBbWidth() && copy.getBbWidth() < 1;
        });
        interactWith(mc, "catch it", new ItemStack(ModItems.STARTER_JAR.get()));
        expect("it is back in a jar", (level, player) -> {
            JarContents caught = player.getMainHandItem().get(ModDataComponents.JAR);
            return blobs(level).isEmpty() && caught.fill() == 4 && caught.culture().orElseThrow().lineage().parents().size() == 2
                    && isDone(level, player, "caught_dough_blob");
        });
        step(5, "take the old jar away", () -> server((level, player) -> level.removeBlock(JAR, false)));
        step(5, "put it back", () -> click(mc, JAR.below()));
        expect("home again", (level, player) -> culture(level).name().equals("Bubbles") && level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.HAPPY);
        step(5, "burn a blob", () -> server((level, player) -> {
            DoughBlob victim = spawnBlob(level, 3.5, 8.5, Strain.BOG, 1, 0);
            victim.igniteForSeconds(10);
            victim.hurt(level.damageSources().playerAttack(player), 100);
        }));
        expect("burnt blobs are bread", (level, player) -> !find(level, player, Items.BREAD).isEmpty());
        step(5, "drown one in lava", () -> server((level, player) -> {
            level.getEntitiesOfClass(ItemEntity.class, new AABB(JAR).inflate(16)).forEach(ItemEntity::discard);
            level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT).set(false, level.getServer());
            level.setBlockAndUpdate(LAVA, Blocks.LAVA.defaultBlockState());
            DoughBlob victim = spawnBlob(level, LAVA.getX() + 0.5, LAVA.getZ() + 0.5, Strain.EMBER, 3, 0);
            victim.setNoAi(true);
            victim.teleportTo(victim.getX(), LAVA.getY() + 0.2, victim.getZ());
            victim.setCustomName(Component.literal("Cinder"));
        }));
        waitFor("watch it sink", 200);
        expect("a scoop survives the lava", (level, player) -> {
            List<ItemEntity> left = level.getEntitiesOfClass(ItemEntity.class, new AABB(LAVA).inflate(4));
            level.removeBlock(LAVA, false);
            level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT).set(true, level.getServer());
            check(blobs(level).isEmpty(), "the blob is still alive");
            check(left.size() == 1, "expected only a scoop but found " + left);
            Culture saved = left.getFirst().getItem().get(ModDataComponents.CULTURE);
            return saved.name().equals("Cinder") && saved.genes().main() == Strain.EMBER;
        });
    }

    private static ItemStack frosty() {
        ItemStack scoop = new ItemStack(ModItems.STARTER_BOWL.get());
        scoop.set(ModDataComponents.CULTURE, Culture.of(Strain.FROST, 20).withName("Frosty"));
        scoop.set(ModDataComponents.SCOOPED_BY, "Alex");
        return scoop;
    }

    private static boolean isDone(ServerLevel level, ServerPlayer player, String advancement) {
        return player.getAdvancements().getOrStartProgress(level.getServer().getAdvancements().get(StartersDelight.id(advancement))).isDone();
    }

    private static List<DoughBlob> blobs(ServerLevel level) {
        return level.getEntitiesOfClass(DoughBlob.class, new AABB(JAR).inflate(24), DoughBlob::isAlive);
    }

    private static DoughBlob blob(ServerLevel level) {
        return blobs(level).getFirst();
    }

    private static void interactWith(Minecraft mc, String name, ItemStack stack) {
        step(5, "hold: " + name, () -> server((level, player) -> player.setItemInHand(InteractionHand.MAIN_HAND, stack)));
        step(5, name, () -> interact(mc));
    }

    private static void interact(Minecraft mc) {
        DoughBlob target = mc.level.getEntitiesOfClass(DoughBlob.class, mc.player.getBoundingBox().inflate(4)).getFirst();
        mc.gameMode.interact(mc.player, target, InteractionHand.MAIN_HAND);
    }

    private static DoughBlob spawnBlob(ServerLevel level, double x, double z, Strain strain, int size, int meals) {
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.put("culture", Culture.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, Culture.of(strain, 0)).getOrThrow());
        tag.putInt("size", size);
        tag.putInt("meals", meals);
        DoughBlob blob = ModEntities.DOUGH_BLOB.get().create(level);
        blob.readAdditionalSaveData(tag);
        blob.moveTo(x, Y, z, 180, 0);
        blob.setYBodyRot(180);
        blob.setYHeadRot(180);
        level.addFreshEntity(blob);
        return blob;
    }

    // ------------------------------------------------------------ scene

    private static void buildBlobs(ServerLevel level, ServerPlayer player) {
        for (int x = -5; x <= 5; x++) level.removeBlock(new BlockPos(x, Y, 3), false);
        for (Strain strain : Strain.values()) {
            spawnBlob(level, 2.6 - strain.ordinal() * 1.4, 3.2, strain, strain.ordinal() + 1, strain.ordinal() % 2 == 0 ? 0 : 3).setNoAi(true);
        }
    }

    private static void buildScene(ServerLevel level, ServerPlayer player) {
        level.setDayTime(6000);
        for (int x = -5; x <= 5; x++) for (int z = 3; z <= 4; z++) level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());

        WorldClock now = WorldClock.now(level);
        List<Consumer<StarterJarBlockEntity>> jars = new ArrayList<>();
        jars.add(jar -> {});
        jars.add(jar -> jar.setContents(JarContents.water()));
        jars.add(jar -> jar.setContents(JarContents.batter(now, "Alex")));
        jars.add(jar -> jar.setContents(starter(Strain.MEADOW, 0, 4, now)));
        jars.add(jar -> jar.setContents(starter(Strain.FROST, 0, 3, now)));
        jars.add(jar -> jar.setContents(starter(Strain.BOG, 0, 2, now)));
        jars.add(jar -> jar.setContents(starter(Strain.EMBER, 0, 4, now)));
        jars.add(jar -> jar.setContents(starter(Strain.MEADOW, Config.hungryTicks(), 3, now)));
        jars.add(jar -> jar.setContents(starter(Strain.MEADOW, Config.sourTicks(), 3, now)));
        level.setBlockAndUpdate(new BlockPos(-5, Y - 1, 4), Blocks.PACKED_ICE.defaultBlockState());
        jars.add(jar -> jar.setContents(starter(Strain.MEADOW, 0, 3, now)));
        for (int i = 0; i < jars.size(); i++) {
            BlockPos pos = new BlockPos(4 - i, Y, 4);
            level.setBlockAndUpdate(pos, ModBlocks.STARTER_JAR.get().defaultBlockState());
            jars.get(i).accept((StarterJarBlockEntity) level.getBlockEntity(pos));
        }

        BlockState raw = ModBlocks.RAW_LOAF.get().defaultBlockState();
        BlockState baked = ModBlocks.SOURDOUGH_LOAF.get().defaultBlockState();
        loaf(level, 4, raw.setValue(RawLoafBlock.RISE, 0), Strain.MEADOW, 0L);
        loaf(level, 3, raw.setValue(RawLoafBlock.RISE, 1), Strain.MEADOW, 0L);
        loaf(level, 2, raw.setValue(RawLoafBlock.RISE, 2), Strain.MEADOW, ScorePattern.PRESETS[1]);
        loaf(level, 1, baked, Strain.MEADOW, ScorePattern.PRESETS[1]);
        loaf(level, 0, baked, Strain.FROST, ScorePattern.PRESETS[2]);
        loaf(level, -1, baked, Strain.BOG, ScorePattern.PRESETS[3]);
        loaf(level, -2, baked, Strain.EMBER, ScorePattern.PRESETS[0]);
        loaf(level, -3, baked.setValue(BakedLoafBlock.EATEN, 2), Strain.MEADOW, ScorePattern.PRESETS[1]);
        // Turned to the side: the pattern has to turn with the model.
        loaf(level, -4, baked.setValue(LoafBlock.FACING, Direction.EAST).setValue(BakedLoafBlock.EATEN, 1), Strain.EMBER, ScorePattern.PRESETS[3]);

        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.connection.teleport(0.5, Y + 0.6, 0.2, 0, 22);
    }

    private static JarContents starter(Strain strain, long hunger, int fill, WorldClock now) {
        return new JarContents(JarContents.Stage.STARTER, Optional.of(Culture.of(strain, 0)), hunger, fill, Optional.of(now), "");
    }

    private static void loaf(ServerLevel level, int x, BlockState state, Strain strain, long pattern) {
        BlockPos pos = new BlockPos(x, Y, 3);
        level.setBlockAndUpdate(pos, state);
        ((LoafBlockEntity) level.getBlockEntity(pos)).setData(LoafData.of(strain, Maturity.YOUNG, "", pattern));
    }

    // ------------------------------------------------------------ actions

    private interface ServerAction {
        void run(ServerLevel level, ServerPlayer player);
    }

    private interface ServerCheck {
        boolean test(ServerLevel level, ServerPlayer player);
    }

    private static void step(int waitTicks, String name, Runnable action) {
        STEPS.add(new Step(waitTicks, () -> true, name, action));
    }

    /** Waits for something to happen, but not longer than the given time. The server runs faster than the client here. */
    private static void waitFor(String name, int serverTicks, ServerCheck event) {
        STEPS.add(new Step(2, () -> {
            boolean[] done = {false};
            server((level, player) -> done[0] = level.getGameTime() - waitingSince >= serverTicks || event.test(level, player));
            return done[0];
        }, name, () -> {}));
    }

    private static void waitFor(String name, int serverTicks) {
        waitFor(name, serverTicks, (level, player) -> false);
    }

    private static void server(ServerAction action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.submit(() -> action.run(server.overworld(), server.getPlayerList().getPlayers().getFirst())).join();
    }

    private static void look(double x, double y, double z, float yaw, float pitch) {
        step(5, "move camera", () -> server((level, player) -> player.connection.teleport(x, y, z, yaw, pitch)));
    }

    /** Puts an item into the main hand and right-clicks a block with it, through the normal client code. */
    private static void useWith(String name, ItemStack stack, BlockPos pos) {
        step(5, "hold: " + name, () -> server((level, player) -> player.setItemInHand(InteractionHand.MAIN_HAND, stack)));
        step(5, name, () -> click(Minecraft.getInstance(), pos));
    }

    private static void click(Minecraft mc, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
    }

    private static void passTime(String name, long ticks) {
        step(5, name, () -> server((level, player) -> level.setDayTime(level.getDayTime() + ticks)));
        waitFor("settle", 25);
    }

    private static void expect(String name, ServerCheck condition) {
        step(5, "check: " + name, () -> server((level, player) -> check(condition.test(level, player), name)));
    }

    private static ItemStack raw(LoafData data, boolean risen) {
        ItemStack loaf = new ItemStack(ModItems.RAW_LOAF.get());
        loaf.set(ModDataComponents.LOAF, data);
        if (risen) loaf.set(ModDataComponents.RISEN, Unit.INSTANCE);
        return loaf;
    }

    /** Finds an item in the player's inventory or lying around nearby. */
    private static ItemStack find(ServerLevel level, ServerPlayer player, Item item) {
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) return stack;
        return level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6), entity -> entity.getItem().is(item))
                .stream().findFirst().map(ItemEntity::getItem).orElseThrow(() -> new IllegalStateException("cannot find " + item));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static Culture culture(ServerLevel level) {
        return ((StarterJarBlockEntity) level.getBlockEntity(JAR)).contents().culture().orElseThrow();
    }

    private static Button button(ScoringScreen screen, String key) {
        return screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> ((AbstractWidget) button).getMessage().getString().equals(Component.translatable(key).getString()))
                .findFirst().orElseThrow();
    }

    private static void hover(Minecraft mc, int column) {
        double scale = mc.getWindow().getGuiScale();
        double x = ((mc.getWindow().getGuiScaledWidth() - 176) / 2.0 + 16 + 18 * column) * scale;
        double y = ((mc.getWindow().getGuiScaledHeight() - 166) / 2.0 + 92) * scale;
        // The virtual display has no real mouse, so tell the game directly.
        try {
            for (var entry : java.util.Map.of("xpos", x, "ypos", y).entrySet()) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(entry.getKey());
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, entry.getValue());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> LOGGER.info("[visualtest] {}", message.getString()));
    }
}
