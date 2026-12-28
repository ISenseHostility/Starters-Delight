package dev.startersdelight.test;

import com.mojang.logging.LogUtils;
import dev.startersdelight.Config;
import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.block.LoafBlock;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.block.StarterJarBlock;
import dev.startersdelight.block.StarterJarBlockEntity;
import dev.startersdelight.client.ScoringScreen;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Maturity;
import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.culture.Strain;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModItems;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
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
    private static final BlockPos LOAF = new BlockPos(0, Y, 11);
    private static final BlockPos FURNACE = new BlockPos(-1, Y, 11);
    private static final BlockPos STOVE = new BlockPos(-2, Y, 11);
    private static final BlockPos SECOND_LOAF = new BlockPos(2, Y, 11);
    private static final LoafData STOVE_LOAF = new LoafData(Strain.EMBER, Maturity.HEIRLOOM, "Cinder", ScorePattern.PRESETS[3]);

    private record Step(int waitTicks, String name, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static int wait;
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
            plan(mc);
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null || STEPS.isEmpty()) return;
        if (++wait < STEPS.peek().waitTicks) return;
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

    private static void plan(Minecraft mc) {
        step(40, "build scene", () -> server(VisualTest::buildScene));
        step(60, "screenshot jars", () -> shot(mc, "1_jars"));
        look(0.5, Y + 1.3, 1.6, 0, 52);
        step(20, "screenshot loaves", () -> shot(mc, "2_loaves"));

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
        useWith("place jar", new ItemStack(ModItems.STARTER_JAR.get()), JAR.below());
        useWith("pour water", PotionContents.createItemStack(Items.POTION, Potions.WATER), JAR);
        useWith("add flour", new ItemStack(ModItems.FLOUR.get(), 4), JAR);
        expect("jar holds batter", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.BATTER);
        passTime("wait for yeast", Config.catchTicks());
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.set(DataComponents.CUSTOM_NAME, Component.literal("Bubbles"));
        useWith("name it", tag, JAR);
        expect("starter is happy and named", (level, player) -> level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.HAPPY
                && culture(level).name().equals("Bubbles") && culture(level).strain() == Strain.MEADOW);
        useWith("take a scoop", new ItemStack(Items.BOWL), JAR);
        step(5, "craft dough", () -> server((level, player) -> {
            Item dough = vectorwing.farmersdelight.common.registry.ModItems.WHEAT_DOUGH.get();
            CraftingInput grid = CraftingInput.of(2, 1, List.of(player.getMainHandItem().copy(), new ItemStack(dough)));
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
        step(5, "screenshot carving", () -> shot(mc, "3_carving"));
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
        step(215, "take bread out", () -> server((level, player) -> {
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
        step(10, "screenshot kitchen", () -> shot(mc, "4_kitchen"));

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
                slice.set(ModDataComponents.LOAF, new LoafData(strain, Maturity.HEIRLOOM, "", 0L));
                slice.finishUsingItem(level, player);
            }
            check(player.getEffect(MobEffects.FIRE_RESISTANCE).getDuration() == 480, "ember");
            check(player.getEffect(MobEffects.WEAKNESS).getDuration() == 400 && player.getEffect(MobEffects.WEAKNESS).getAmplifier() == 1, "bog");
            check(player.getEffect(MobEffects.DIG_SPEED).getDuration() == 1000, "bog must leave good effects alone");
            player.setTicksFrozen(100);
        }));
        expect("frostproof thaws", (level, player) -> player.getTicksFrozen() == 0);

        step(5, "break the jar", () -> server((level, player) -> {
            level.destroyBlock(JAR, true, player);
            ItemStack dropped = find(level, player, ModItems.STARTER_JAR.get()).copy();
            level.getEntitiesOfClass(ItemEntity.class, new AABB(JAR).inflate(3)).forEach(ItemEntity::discard);
            check(dropped.getHoverName().getString().equals("Bubbles"), "dropped " + dropped);
            player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        }));
        step(5, "put the jar back", () -> click(mc, JAR.below()));
        expect("the starter survived the move", (level, player) -> culture(level).name().equals("Bubbles")
                && culture(level).origin().isPresent() && level.getBlockState(JAR).getValue(StarterJarBlock.MOOD) == Mood.HAPPY);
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
        expect("biomes give the right strain", (level, player) -> {
            var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
            return Strain.forBiome(biomes.getHolderOrThrow(Biomes.SWAMP)) == Strain.BOG
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.MANGROVE_SWAMP)) == Strain.BOG
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.JAGGED_PEAKS)) == Strain.FROST
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.SNOWY_TAIGA)) == Strain.FROST
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.BASALT_DELTAS)) == Strain.EMBER
                    && Strain.forBiome(biomes.getHolderOrThrow(Biomes.DESERT)) == Strain.MEADOW;
        });
        expect("stove baked the loaf", (level, player) -> STOVE_LOAF.equals(find(level, player, ModItems.SOURDOUGH_LOAF.get()).get(ModDataComponents.LOAF)));

        step(5, "inventory", () -> server((level, player) -> {
            level.setDayTime(6000);
            player.getInventory().clearContent();
            ItemStack jar = new ItemStack(ModItems.STARTER_JAR.get());
            jar.applyComponents(level.getBlockEntity(JAR).collectComponents());
            player.getInventory().setItem(9, jar);
            ItemStack bread = new ItemStack(ModItems.SOURDOUGH_LOAF.get(), 3);
            bread.set(ModDataComponents.LOAF, new LoafData(Strain.BOG, Maturity.HEIRLOOM, "Swampy", ScorePattern.PRESETS[3]));
            player.getInventory().setItem(10, bread);
            int slot = 11;
            for (Item item : new Item[] {ModItems.FLOUR.get(), ModItems.SCORING_STENCIL.get(), ModItems.RAW_LOAF.get()}) {
                player.getInventory().setItem(slot++, new ItemStack(item));
            }
            for (Strain strain : Strain.values()) {
                ItemStack bowl = new ItemStack(ModItems.STARTER_BOWL.get());
                bowl.set(ModDataComponents.CULTURE, Culture.of(strain, 8));
                player.getInventory().setItem(slot, bowl);
                ItemStack slice = new ItemStack(ModItems.SOURDOUGH_SLICE.get());
                slice.set(ModDataComponents.LOAF, new LoafData(strain, Maturity.OLD, "", 0L));
                player.getInventory().setItem(slot++ + 9, slice);
            }
        }));
        step(5, "open inventory", () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(5, "hover jar", () -> hover(mc, 0));
        step(10, "screenshot jar tooltip", () -> shot(mc, "5_jar_tooltip"));
        step(5, "hover bread", () -> hover(mc, 1));
        step(10, "screenshot bread tooltip", () -> shot(mc, "6_bread_tooltip"));
        step(20, "finish", () -> {
            LOGGER.info("[visualtest] FINISHED with {} failures", failures);
            mc.stop();
        });
    }

    // ------------------------------------------------------------ scene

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
        ((LoafBlockEntity) level.getBlockEntity(pos)).setData(new LoafData(strain, Maturity.YOUNG, "", pattern));
    }

    // ------------------------------------------------------------ actions

    private interface ServerAction {
        void run(ServerLevel level, ServerPlayer player);
    }

    private interface ServerCheck {
        boolean test(ServerLevel level, ServerPlayer player);
    }

    private static void step(int waitTicks, String name, Runnable action) {
        STEPS.add(new Step(waitTicks, name, action));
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
        step(25, "settle", () -> {});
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
