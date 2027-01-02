package dev.startersdelight.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import dev.startersdelight.Config;
import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.block.LoafBlock;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.block.StarterJarBlock;
import dev.startersdelight.block.StarterJarBlockEntity;
import dev.startersdelight.compat.Mc;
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
import dev.startersdelight.registry.ModItemData;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModTags;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Plays through the mod in a throwaway singleplayer world: from an empty jar to eaten bread and back, with the same clicks
 * a player makes. Saves screenshots and prints one line per step. Only part of the game with -Pplaytest, see README.
 */
public final class Playtest {
    private static final Logger LOGGER = LoggerFactory.getLogger("playtest");
    private static final int Y = -59;
    private static final BlockPos JAR = new BlockPos(1, Y, 11);
    private static final BlockPos LAVA = new BlockPos(6, Y - 1, 6);
    private static final BlockPos GIFT = new BlockPos(0, Y, 12);
    private static final BlockPos SOUR_JAR = new BlockPos(-2, Y, 12);
    private static final BlockPos LOAF = new BlockPos(0, Y, 11);
    private static final BlockPos FURNACE = new BlockPos(-1, Y, 11);
    private static final BlockPos STOVE = new BlockPos(-2, Y, 11);
    private static final BlockPos SECOND_LOAF = new BlockPos(2, Y, 11);
    private static final BlockPos CAMPFIRE = new BlockPos(-3, Y, 11);
    private static final BlockPos BOARD = new BlockPos(3, Y, 11);
    /** So far away that it is unloaded, saved and loaded again when the player leaves and comes back. */
    private static final BlockPos FAR = new BlockPos(3000, Y, 11);
    private static final LoafData CINDER = LoafData.of(Strain.EMBER, Maturity.HEIRLOOM, "Cinder", ScorePattern.PRESETS[3]);
    private static final Culture TRAVELLER = Culture.of(Strain.FROST, 12).withName("Traveller");

    /** Runs its action after some client ticks, once it is ready. */
    private record Step(int waitTicks, BooleanSupplier ready, String name, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static int wait;
    private static long waitingSince;
    private static int failures;
    private static int passed;
    private static int onBoard;
    private static boolean started;
    private static boolean finished;

    private Playtest() {}

    /** Called by the agent. Ticks along on the game's own thread until everything is done. */
    public static void run() throws InterruptedException {
        if (System.getProperty("startersdelight.player") != null) {
            RemotePlayer.run();
            return;
        }
        while (!finished) {
            Thread.sleep(50);
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) CompletableFuture.runAsync(() -> tick(mc), mc).join();
        }
    }

    private static void tick(Minecraft mc) {
        if (!started) {
            if (!PlaytestMc.isAtTitleScreen(mc)) return;
            started = true;
            PlaytestMc.createWorld(mc, "playtest-" + System.currentTimeMillis());
            step(60, "build scene", () -> server(Playtest::buildScene));
            planLooks();
            planStarter(mc);
            planMerging(mc);
            planBlob(mc);
            planBaking(mc);
            planEating();
            planInventory(mc);
            if (withEmi()) planGuide(mc);
            planJourney();
            step(20, "finish", () -> {
                LOGGER.info("FINISHED: {} checks passed, {} failures", passed, failures);
                finished = true;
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
            LOGGER.info("done: {}", step.name);
        } catch (Throwable t) {
            failures++;
            LOGGER.error("FAILED: {}", step.name, t);
        }
    }

    // ------------------------------------------------------------ plans

    private static void planLooks() {
        look(0.5, Y + 0.6, 0.2, 0, 22);
        shot(60, "1_jars");
        look(0.5, Y + 1.3, 1.6, 0, 52);
        shot(20, "2_loaves");
        step(5, "build blob scene", () -> server((level, player) -> {
            for (int x = -5; x <= 5; x++) level.removeBlock(new BlockPos(x, Y, 3), false);
            for (Strain strain : Strain.values()) {
                spawnBlob(level, 2.6 - strain.ordinal() * 1.4, Y, 3.2, Culture.of(strain, 0), strain.ordinal() + 1, strain.ordinal() % 2 == 0 ? 0 : 3, "NoAI:1b");
            }
        }));
        look(0.5, Y + 0.3, 0.6, 0, 12);
        shot(30, "3_blobs");
        step(5, "clear the scene", () -> server((level, player) -> {
            // The jars would all turn into blobs when time passes.
            for (int x = -5; x <= 4; x++) level.removeBlock(new BlockPos(x, Y, 4), false);
            blobs(level).forEach(DoughBlob::discard);
            command(level, "tick rate 60"); // Does not exist in 1.20.1, which just takes a little longer
        }));
        look(0.5, Y + 0.2, 9.2, 0, 25);
        expect("tags are complete", (level, player) -> new ItemStack(Items.SHEARS).is(ModTags.CARVING_TOOLS)
                && new ItemStack(ModItems.FLOUR.get()).is(ModTags.STARTER_FOOD) && new ItemStack(Items.WHEAT).is(ModTags.DOUGH_BLOB_FOOD)
                && new ItemStack(ModItems.FLOUR.get()).is(ModTags.DOUGH_BLOB_FOOD)
                && Blocks.MAGMA_BLOCK.defaultBlockState().is(ModTags.HEAT_SOURCES) && Blocks.CAMPFIRE.defaultBlockState().is(ModTags.HEAT_SOURCES));
        step(5, "open the creative inventory", () -> KeyMapping.click(InputConstants.getKey("key.keyboard.e")));
        step(30, "check: creative tab", () -> {
            CreativeModeTab tab = null;
            for (CreativeModeTab each : BuiltInRegistries.CREATIVE_MODE_TAB) {
                if (String.valueOf(BuiltInRegistries.CREATIVE_MODE_TAB.getKey(each)).startsWith("startersdelight:")) tab = each;
            }
            check(tab != null && tab.getDisplayItems().size() >= 8, "creative tab: " + (tab == null ? null : tab.getDisplayItems()));
        });
        step(5, "close it", () -> Minecraft.getInstance().player.closeContainer());
        step(5, "survival", () -> server((level, player) -> {
            player.setGameMode(GameType.SURVIVAL);
            for (BlockPos pos : List.of(JAR, LOAF, FURNACE, STOVE, SECOND_LOAF, CAMPFIRE)) level.setBlockAndUpdate(pos.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        }));
    }

    /** The life of a starter: catching, naming, sharing, moving, sleeping and souring. */
    private static void planStarter(Minecraft mc) {
        craft("flour", new ItemStack(ModItems.FLOUR.get()), new ItemStack(Items.WHEAT));
        useWith("place jar", new ItemStack(ModItems.STARTER_JAR.get()), JAR.below());
        useWith("pour water", PlaytestMc.waterBottle(), JAR);
        useWith("add flour", new ItemStack(ModItems.FLOUR.get(), 4), JAR);
        expect("jar holds batter", (level, player) -> mood(level) == Mood.BATTER);
        passTime("wait for yeast", Config.catchTicks());
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        Mc.setCustomName(tag, "Bubbles");
        useWith("name it", tag, JAR);
        expect("starter is happy and named", (level, player) -> mood(level) == Mood.HAPPY
                && culture(level).name().equals("Bubbles") && culture(level).genes().main() == Strain.MEADOW);
        useWith("take a scoop", new ItemStack(Items.BOWL), JAR);
        expect("the scoop knows its starter", (level, player) -> ModItemData.CULTURE.get(player.getMainHandItem()).name().equals("Bubbles")
                && ModItemData.SCOOPED_BY.has(player.getMainHandItem()));
        step(5, "break the jar", () -> server((level, player) -> {
            level.destroyBlock(JAR, true, player);
            ItemStack dropped = find(level, player, ModItems.STARTER_JAR.get()).copy();
            clearItems(level);
            check(dropped.getHoverName().getString().equals("Bubbles"), "dropped " + dropped);
            player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        }));
        step(5, "put the jar back", () -> click(JAR.below()));
        expect("the starter survived the move", (level, player) -> culture(level).name().equals("Bubbles")
                && culture(level).lineage().origin().isPresent() && mood(level) == Mood.HAPPY);
        step(5, "put ice next to it", () -> server((level, player) -> level.setBlockAndUpdate(JAR.south(), Blocks.PACKED_ICE.defaultBlockState())));
        passTime("a long journey", 200L * Config.TICKS_PER_DAY);
        expect("it slept on ice", (level, player) -> mood(level) == Mood.ASLEEP && culture(level).days() < 5);
        step(5, "take the ice away", () -> server((level, player) -> level.setBlockAndUpdate(JAR.south(), Blocks.AIR.defaultBlockState())));
        passTime("neglect it", Config.sourTicks());
        expect("it went sour", (level, player) -> mood(level) == Mood.SOUR);
        useWith("two flour", new ItemStack(ModItems.FLOUR.get(), 2), JAR);
        expect("two flour are not enough", (level, player) -> player.getMainHandItem().getCount() == 2);
        useWith("three flour", new ItemStack(ModItems.FLOUR.get(), 3), JAR);
        expect("it recovered", (level, player) -> mood(level) == Mood.HAPPY);
        expect("biomes give the right strain", (level, player) -> {
            var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
            return Strain.forBiome(biomes.getOrThrow(Biomes.SWAMP)) == Strain.BOG
                    && Strain.forBiome(biomes.getOrThrow(Biomes.MANGROVE_SWAMP)) == Strain.BOG
                    && Strain.forBiome(biomes.getOrThrow(Biomes.JAGGED_PEAKS)) == Strain.FROST
                    && Strain.forBiome(biomes.getOrThrow(Biomes.SNOWY_TAIGA)) == Strain.FROST
                    && Strain.forBiome(biomes.getOrThrow(Biomes.BASALT_DELTAS)) == Strain.EMBER
                    && Strain.forBiome(biomes.getOrThrow(Biomes.DESERT)) == Strain.MEADOW;
        });
    }

    private static void planMerging(Minecraft mc) {
        useWith("offer a scoop", frosty(), JAR);
        expect("merging asks first", (level, player) -> culture(level).genes().second().isEmpty()
                && player.getMainHandItem().is(ModItems.STARTER_BOWL.get()));
        step(5, "confirm", () -> click(JAR));
        expect("two starters became one", (level, player) -> {
            Culture child = culture(level);
            return child.genes().main() == Strain.MEADOW && child.genes().second().equals(Optional.of(Strain.FROST)) && child.name().equals("Bubbles")
                    && child.lineage().parents().size() == 2 && child.days() >= 10 && child.days() < 20
                    && player.getMainHandItem().is(Items.BOWL) && PlaytestMc.hasAdvancement(player, "merged_starters");
        });
        useWith("offer the same scoop again", frosty(), JAR);
        step(5, "try to confirm", () -> click(JAR));
        expect("nothing new to learn", (level, player) -> player.getMainHandItem().is(ModItems.STARTER_BOWL.get()));
        step(5, "batter for a gift", () -> server((level, player) -> jar(level, GIFT, JarContents.batter(WorldClock.now(level), "Steve"))));
        step(5, "use the gift", () -> click(GIFT));
        expect("a gift is remembered", (level, player) -> {
            Culture gift = jar(level, GIFT).contents().culture().orElseThrow();
            level.removeBlock(GIFT, false);
            return gift.lineage().giftFrom().equals("Alex") && gift.name().equals("Frosty");
        });
        step(5, "put a hopper and a dispenser next to jars", () -> server((level, player) -> {
            WorldClock now = WorldClock.now(level);
            jar(level, GIFT, starter(Strain.FROST, Config.hungryTicks(), 2, now));
            level.setBlockAndUpdate(GIFT.above(), Blocks.HOPPER.defaultBlockState());
            ((Container) level.getBlockEntity(GIFT.above())).setItem(0, new ItemStack(ModItems.FLOUR.get(), 5));
            jar(level, SOUR_JAR, starter(Strain.EMBER, Config.sourTicks(), 2, now));
            level.setBlockAndUpdate(SOUR_JAR.west(), Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
            ((Container) level.getBlockEntity(SOUR_JAR.west())).setItem(0, new ItemStack(ModItems.FLOUR.get(), 5));
            level.setBlockAndUpdate(SOUR_JAR.west().above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }));
        waitFor("let them eat", 400, (level, player) -> jar(level, GIFT).contents().fill() == 4 && jar(level, SOUR_JAR).contents().fill() == 3);
        expect("hoppers and dispensers feed starters", (level, player) ->
                level.getBlockState(GIFT).getValue(StarterJarBlock.MOOD) == Mood.HAPPY && ((Container) level.getBlockEntity(GIFT.above())).getItem(0).getCount() == 3
                && level.getBlockState(SOUR_JAR).getValue(StarterJarBlock.MOOD) == Mood.HAPPY && ((Container) level.getBlockEntity(SOUR_JAR.west())).getItem(0).getCount() == 2);
        shot(20, "4_feeding");
        step(5, "take them away", () -> server((level, player) -> {
            for (BlockPos pos : List.of(GIFT.above(), GIFT, SOUR_JAR.west().above(), SOUR_JAR.west(), SOUR_JAR)) {
                if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
                level.removeBlock(pos, false);
            }
        }));
    }

    private static void planBlob(Minecraft mc) {
        List<BlockPos> walls = List.of(JAR.above(), JAR.north(), JAR.east(), JAR.south(), JAR.west());
        step(5, "close the lid", () -> server((level, player) -> {
            // A mutation from the merge would change the deadlines.
            Culture plain = culture(level).withGenes(new Genes(Strain.MEADOW, Optional.of(Strain.FROST), Optional.empty()));
            jar(level, JAR).setContents(JarContents.starter(plain, Optional.of(WorldClock.now(level))));
            for (BlockPos wall : walls) level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        }));
        passTime("neglect it for too long", Config.escapeTicks());
        expect("no room, no escape", (level, player) -> blobs(level).isEmpty() && mood(level) == Mood.SOUR);
        step(5, "open the lid", () -> server((level, player) -> walls.forEach(wall -> level.removeBlock(wall, false))));
        waitFor("wait for it", 25);
        expect("it climbed out", (level, player) -> mood(level) == Mood.EMPTY
                && blob(level).culture().name().equals("Bubbles") && !blob(level).isCalm() && blob(level).size() == 2);

        step(5, "drop some wheat", () -> server((level, player) -> {
            blob(level).teleportTo(3.5, Y, 8.5);
            ItemEntity wheat = new ItemEntity(level, 7.5, Y, 7.5, new ItemStack(Items.WHEAT));
            wheat.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(wheat);
        }));
        waitFor("let it hop there", 600, (level, player) -> blob(level).size() == 3);
        expect("it ate from the floor", (level, player) -> blob(level).size() == 3
                && level.getEntitiesOfClass(ItemEntity.class, new AABB(JAR).inflate(12), item -> item.getItem().is(Items.WHEAT)).isEmpty());
        step(5, "hold still", () -> server((level, player) -> {
            blob(level).setNoAi(true);
            blob(level).teleportTo(0.5, Y, 7.6);
        }));
        interactWith("catch it too early", new ItemStack(ModItems.STARTER_JAR.get()));
        expect("it is too wild", (level, player) -> blobs(level).size() == 1 && !ModItemData.JAR.has(player.getMainHandItem()));
        interactWith("feed it", new ItemStack(ModItems.FLOUR.get(), 3));
        step(5, "feed it again", Playtest::interact);
        expect("it calmed down", (level, player) -> blob(level).isCalm() && blob(level).size() == 4 && player.getMainHandItem().getCount() == 1);
        interactWith("catch it", new ItemStack(ModItems.STARTER_JAR.get()));
        expect("it is back in a jar", (level, player) -> {
            JarContents caught = ModItemData.JAR.get(player.getMainHandItem());
            return blobs(level).isEmpty() && caught.fill() == 4 && caught.culture().orElseThrow().lineage().parents().size() == 2
                    && PlaytestMc.hasAdvancement(player, "caught_dough_blob");
        });
        step(5, "take the old jar away", () -> server((level, player) -> level.removeBlock(JAR, false)));
        step(5, "put it back", () -> click(JAR.below()));
        expect("home again", (level, player) -> culture(level).name().equals("Bubbles") && mood(level) == Mood.HAPPY);
        step(5, "burn a blob", () -> server((level, player) -> {
            spawnBlob(level, 3.5, Y, 8.5, Culture.of(Strain.BOG, 0), 1, 0, "Fire:200s,Tags:[\"victim\"]");
            command(level, "damage @e[tag=victim,limit=1] 100 minecraft:player_attack by @p");
        }));
        expect("burnt blobs are bread", (level, player) -> !find(level, player, Items.BREAD).isEmpty());
        step(5, "drown one in lava", () -> server((level, player) -> {
            clearItems(level);
            command(level, "gamerule doMobLoot false");
            command(level, "gamerule mob_drops false"); // Its name since Minecraft 1.21.11
            level.setBlockAndUpdate(LAVA, Blocks.LAVA.defaultBlockState());
            spawnBlob(level, LAVA.getX() + 0.5, LAVA.getY() + 0.2, LAVA.getZ() + 0.5, Culture.of(Strain.EMBER, 0).withName("Cinder"), 3, 0, "NoAI:1b");
        }));
        waitFor("watch it sink", 400, (level, player) -> blobs(level).isEmpty());
        expect("a scoop survives the lava", (level, player) -> {
            List<ItemEntity> left = level.getEntitiesOfClass(ItemEntity.class, new AABB(LAVA).inflate(4));
            level.removeBlock(LAVA, false);
            command(level, "gamerule doMobLoot true");
            command(level, "gamerule mob_drops true");
            check(blobs(level).isEmpty(), "the blob is still alive");
            check(left.size() == 1, "expected only a scoop but found " + left);
            Culture saved = ModItemData.CULTURE.get(left.get(0).getItem());
            return saved.name().equals("Cinder") && saved.genes().main() == Strain.EMBER;
        });
    }

    /** From a scoop of starter to eaten bread. */
    private static void planBaking(Minecraft mc) {
        step(5, "light the fires", () -> server((level, player) -> {
            clearItems(level);
            level.setBlockAndUpdate(CAMPFIRE, Blocks.CAMPFIRE.defaultBlockState());
            // Campfires throw their food anywhere. Keep it away from the player, who would pick it up.
            for (BlockPos pos : BlockPos.betweenClosed(-7, Y - 1, 10, 3, Y + 3, 10)) level.setBlockAndUpdate(pos, Blocks.BARRIER.defaultBlockState());
            if (withFarmersDelight()) command(level, "setblock -2 " + Y + " 11 farmersdelight:stove[lit=true]");
        }));
        // This takes 30 seconds, so start now and look again at the end.
        useWith("risen loaf on the campfire", raw(CINDER, true), CAMPFIRE);
        expect("the campfire takes it", (level, player) -> player.getMainHandItem().isEmpty() && level.isEmptyBlock(CAMPFIRE.above()));
        ItemStack leftover = ModItemData.CULTURE.on(ModItems.STARTER_BOWL.get(), Culture.of(Strain.EMBER, 100).withName("Cinder"));
        useWith("leftover starter on the campfire", leftover, CAMPFIRE);
        expect("the campfire takes a scoop", (level, player) -> player.getMainHandItem().isEmpty());
        if (withFarmersDelight()) {
            useWith("flat loaf on stove", raw(CINDER, false), STOVE);
            // The stove does not cook it, so it is put down on top instead, where the heat helps it rise.
            expect("a flat loaf goes on top of the stove", (level, player) -> level.getBlockState(STOVE.above()).is(ModBlocks.RAW_LOAF.get()));
            step(5, "clear the stove", () -> server((level, player) -> level.removeBlock(STOVE.above(), false)));
            useWith("risen loaf on stove", raw(CINDER, true), STOVE);
            expect("stove takes a risen loaf", (level, player) -> player.getMainHandItem().isEmpty() && level.isEmptyBlock(STOVE.above()));
            useWith("leftover starter on the stove", leftover, STOVE);
            expect("the stove takes a scoop", (level, player) -> player.getMainHandItem().isEmpty());
            craft("a loaf with wheat dough", raw(TRAVELLER.toLoaf(), false),
                    ModItemData.CULTURE.on(ModItems.STARTER_BOWL.get(), TRAVELLER), new ItemStack(item("farmersdelight:wheat_dough")));
        }

        ItemStack scoop = ModItemData.CULTURE.on(ModItems.STARTER_BOWL.get(), Culture.of(Strain.MEADOW, 0).withName("Bubbles"));
        ItemStack flour = new ItemStack(ModItems.FLOUR.get());
        ItemStack loaf = raw(Culture.of(Strain.MEADOW, 0).withName("Bubbles").toLoaf(), false);
        ItemStack three = loaf.copy();
        three.setCount(3);
        craft("a loaf", loaf, scoop, flour);
        craft("three loaves", three, scoop, flour, flour, flour);
        craft("a jar", new ItemStack(ModItems.STARTER_JAR.get()), new ItemStack(Items.STRING), new ItemStack(item("minecraft:white_carpet")), new ItemStack(Items.STRING),
                new ItemStack(Items.GLASS_PANE), ItemStack.EMPTY, new ItemStack(Items.GLASS_PANE),
                new ItemStack(Items.GLASS_PANE), new ItemStack(Items.GLASS_PANE), new ItemStack(Items.GLASS_PANE));
        useWith("place loaf", loaf, LOAF.below());
        passTime("let it rise", Config.riseTicks());
        expect("loaf has risen", (level, player) -> RawLoafBlock.isRisen(level.getBlockState(LOAF)));
        passTime("morning", 12000);
        useWith("click with a carving tool", carvingTool(), LOAF);
        step(20, "draw", () -> {
            press("screen.startersdelight.preset");
            press("screen.startersdelight.preset");
        });
        shot(5, "4_carving");
        step(5, "carve", () -> press("screen.startersdelight.carve"));
        expect("loaf is carved", (level, player) -> loaf(level, LOAF).data().pattern() == ScorePattern.PRESETS[1]
                && player.getMainHandItem().getDamageValue() == 1);
        step(5, "pick up and bake", () -> server((level, player) -> {
            ItemStack risen = drops(level, LOAF).get(0);
            level.removeBlock(LOAF, false);
            level.setBlockAndUpdate(FURNACE, Blocks.FURNACE.defaultBlockState());
            risen.setCount(2);
            furnace(level).setItem(0, risen);
            furnace(level).setItem(1, new ItemStack(Items.COAL));
        }));
        waitFor("wait for the furnace", 700, (level, player) -> furnace(level).getItem(2).getCount() == 2);
        step(5, "check: take bread out", () -> server((level, player) -> {
            ItemStack bread = furnace(level).getItem(2);
            check(bread.is(ModItems.SOURDOUGH_LOAF.get()) && bread.getCount() == 2, "furnace made " + bread);
            LoafData data = ModItemData.LOAF.get(bread);
            check(data != null && data.pattern() == ScorePattern.PRESETS[1] && data.starterName().equals("Bubbles"), "bread forgot its past: " + data);
            ItemStack one = bread.copy();
            one.setCount(1);
            furnace(level).setItem(0, raw(CINDER, true));
            player.setItemInHand(InteractionHand.MAIN_HAND, one);
        }));
        waitFor("bake another starter's loaf", 230);
        expect("different loaves do not mix", (level, player) -> furnace(level).getItem(2).getCount() == 2
                && ModItemData.LOAF.get(furnace(level).getItem(2)).starterName().equals("Bubbles") && furnace(level).getItem(0).getCount() == 1);
        step(5, "place bread", () -> click(LOAF.below()));
        step(5, "bake leftovers", () -> server((level, player) -> {
            ItemStack scoops = leftover.copy();
            scoops.setCount(2);
            furnace(level).setItem(2, ItemStack.EMPTY);
            furnace(level).setItem(0, scoops);
        }));
        waitFor("wait for the pancakes", 1200, (level, player) -> furnace(level).getItem(2).getCount() == 2);
        expect("a furnace turns scoops into pancakes", (level, player) -> furnace(level).getItem(2).is(ModItems.SOURDOUGH_PANCAKES.get())
                && furnace(level).getItem(2).getCount() == 2 && CINDER.withPattern(0L).equals(ModItemData.LOAF.get(furnace(level).getItem(2))));
    }

    private static void planEating() {
        step(5, "get hungry", () -> server((level, player) -> player.getFoodData().setFoodLevel(8)));
        useWith("eat a slice", ItemStack.EMPTY, LOAF);
        expect("one slice eaten", (level, player) -> level.getBlockState(LOAF).getValue(BakedLoafBlock.EATEN) == 1 && player.getFoodData().getFoodLevel() >= 11
                && effect(player, withFarmersDelight() ? "farmersdelight.nourishment" : "startersdelight.hearty") != null);
        shot(10, "5_kitchen");

        useWith("place a second loaf", raw(LoafData.DEFAULT, true), SECOND_LOAF.below());
        useWith("copy with stencil", new ItemStack(ModItems.SCORING_STENCIL.get()), LOAF);
        step(5, "carve with stencil", () -> click(SECOND_LOAF));
        expect("stencil copied the pattern", (level, player) -> loaf(level, SECOND_LOAF).data().pattern() == ScorePattern.PRESETS[1]);
        useWith("cut a slice", carvingTool(), LOAF);
        expect("slice dropped", (level, player) -> level.getBlockState(LOAF).getValue(BakedLoafBlock.EATEN) == 2
                && ModItemData.LOAF.get(find(level, player, ModItems.SOURDOUGH_SLICE.get())).starterName().equals("Bubbles"));
        expect("a cut loaf breaks into slices", (level, player) -> {
            List<ItemStack> drops = drops(level, LOAF);
            return drops.size() == 1 && drops.get(0).getCount() == 2 && drops.get(0).is(ModItems.SOURDOUGH_SLICE.get())
                    && ModItemData.LOAF.get(drops.get(0)).starterName().equals("Bubbles");
        });

        if (withFarmersDelight()) planCuttingBoard();

        step(5, "check: eat other strains", () -> server((level, player) -> {
            command(level, "effect give @p minecraft:weakness 50 1");
            command(level, "effect give @p minecraft:haste 50");
            for (Strain strain : List.of(Strain.EMBER, Strain.FROST, Strain.BOG)) eat(level, player, LoafData.of(strain, Maturity.HEIRLOOM, "", 0L));
            check(duration(player, "minecraft.fire_resistance") == 480, "ember: " + player.getActiveEffects());
            check(duration(player, "minecraft.weakness") == 400 && effect(player, "minecraft.weakness").getAmplifier() == 1, "bog: " + player.getActiveEffects());
            check(duration(player, "minecraft.haste") == 1000, "bog must leave good effects alone: " + player.getActiveEffects());
            player.setTicksFrozen(100);
        }));
        expect("frostproof thaws", (level, player) -> player.getTicksFrozen() == 0);
        step(5, "check: eat mixed bread", () -> server((level, player) -> {
            player.removeAllEffects();
            eat(level, player, new LoafData(new Genes(Strain.FROST, Optional.of(Strain.EMBER), Optional.of(Mutation.POTENT)), Maturity.HEIRLOOM, "", 0L));
            // 480 ticks from a pure ember heirloom, half of it as second strain, half as much again from the mutation.
            check(duration(player, "minecraft.fire_resistance") == 360, "second strain: " + player.getActiveEffects());
            check(effect(player, "startersdelight.frostproof") != null, "main strain: " + player.getActiveEffects());
        }));
        step(5, "check: eat pancakes", () -> server((level, player) -> {
            player.removeAllEffects();
            player.getInventory().clearContent();
            player.getFoodData().setFoodLevel(8);
            ItemStack two = ModItemData.LOAF.on(ModItems.SOURDOUGH_PANCAKES.get(), CINDER.withPattern(0L));
            two.setCount(2);
            ItemStack one = two.finishUsingItem(level, player);
            check(duration(player, "minecraft.fire_resistance") == 240, "pancakes work half as strong: " + player.getActiveEffects());
            check(one.is(ModItems.SOURDOUGH_PANCAKES.get()) && one.getCount() == 1 && find(level, player, Items.BOWL).getCount() == 1, "the bowl of the first: " + one);
            check(player.getFoodData().getFoodLevel() == 13, "food level " + player.getFoodData().getFoodLevel());
            ItemStack none = one.finishUsingItem(level, player);
            check(none.is(Items.BOWL) && none.getCount() == 1, "the bowl of the last: " + none);

            for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            two.setCount(2);
            two.finishUsingItem(level, player);
            List<ItemEntity> bowls = level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4), item -> item.getItem().is(Items.BOWL));
            check(bowls.size() == 1, "without room, the bowl falls on the ground: " + bowls);
            bowls.forEach(ItemEntity::discard);
            player.getInventory().clearContent();
        }));
        int baked = withFarmersDelight() ? 2 : 1;
        waitFor("wait for the campfire", 1000, (level, player) -> count(cinders(level)) == baked);
        expect("the campfire" + (baked == 2 ? " and the stove" : "") + " baked a loaf", (level, player) -> count(cinders(level)) == baked
                && cinders(level).stream().allMatch(item -> CINDER.equals(ModItemData.LOAF.get(item.getItem()))));
        waitFor("wait for the pancakes", 1000, (level, player) -> count(pancakes(level)) == baked);
        expect("the campfire" + (baked == 2 ? " and the stove" : "") + " baked pancakes", (level, player) -> count(pancakes(level)) == baked
                && pancakes(level).stream().allMatch(item -> CINDER.withPattern(0L).equals(ModItemData.LOAF.get(item.getItem()))));
    }

    private static void planCuttingBoard() {
        step(5, "put a cutting board down", () -> server((level, player) -> {
            level.setBlockAndUpdate(BOARD.below(), Blocks.SPRUCE_PLANKS.defaultBlockState());
            command(level, "setblock " + BOARD.getX() + " " + Y + " " + BOARD.getZ() + " farmersdelight:cutting_board");
        }));
        ItemStack loaves = ModItemData.LOAF.on(ModItems.SOURDOUGH_LOAF.get(), CINDER);
        loaves.setCount(2);
        useWith("put bread on the board", loaves, BOARD);
        expect("the board takes bread", (level, player) -> {
            onBoard = 2 - player.getMainHandItem().getCount(); // Older boards only hold one
            return onBoard > 0;
        });
        look(3.5, Y + 0.2, 9.4, 0, 40);
        shot(20, "5_cutting_board");
        look(0.5, Y + 0.2, 9.2, 0, 25);
        useWith("slice it", carvingTool(), BOARD);
        expect("a loaf on the board becomes four slices", (level, player) -> player.getMainHandItem().getDamageValue() == 1 && count(cinderSlices(level)) == 4);
        step(5, "slice the rest", () -> {
            if (onBoard > 1) click(BOARD); // An empty board would take the knife
        });
        expect("every loaf gives four slices that know their starter", (level, player) -> {
            List<ItemEntity> slices = cinderSlices(level);
            boolean good = count(slices) == 4 * onBoard && player.getMainHandItem().getDamageValue() == onBoard
                    && slices.stream().allMatch(item -> CINDER.withPattern(0L).equals(ModItemData.LOAF.get(item.getItem())));
            slices.forEach(ItemEntity::discard);
            level.removeBlock(BOARD, false);
            return good;
        });
    }

    /** The pages in the recipe viewer EMI, if the game runs with it. */
    private static void planGuide(Minecraft mc) {
        step(5, "open the inventory for EMI", () -> PlaytestMc.openScreen(mc, new InventoryScreen(mc.player)));
        for (String page : List.of("starter_jar", "starter_bowl", "raw_sourdough_loaf", "sourdough_slice", "scoring_stencil")) {
            step(20, "check: EMI explains " + page, () -> {
                try {
                    Class<?> api = Class.forName("dev.emi.emi.api.EmiApi");
                    Object manager = api.getMethod("getRecipeManager").invoke(null);
                    Class<?> type = Class.forName("dev.emi.emi.api.recipe.EmiRecipe");
                    for (Object recipe : (List<?>) Class.forName("dev.emi.emi.api.recipe.EmiRecipeManager").getMethod("getRecipes").invoke(manager)) {
                        if (!String.valueOf(type.getMethod("getId").invoke(recipe)).contains("startersdelight/" + page)) continue;
                        api.getMethod("displayRecipe", type).invoke(null, recipe);
                        check(true, page);
                        return;
                    }
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
                check(false, "no page about " + page);
            });
            shot(20, "10_emi_" + page);
        }
        step(5, "close EMI", () -> mc.player.closeContainer());
    }

    private static void planInventory(Minecraft mc) {
        step(5, "fill the inventory", () -> server((level, player) -> {
            command(level, "time set 6000");
            player.getInventory().clearContent();
            ItemStack full = drops(level, JAR).get(0);
            player.getInventory().setItem(9, full);
            ItemStack bread = ModItemData.LOAF.on(ModItems.SOURDOUGH_LOAF.get(), LoafData.of(Strain.BOG, Maturity.HEIRLOOM, "Swampy", ScorePattern.PRESETS[3]));
            bread.setCount(3);
            player.getInventory().setItem(10, bread);
            int slot = 11;
            for (Item item : List.of(ModItems.FLOUR.get(), ModItems.SCORING_STENCIL.get(), ModItems.RAW_LOAF.get())) {
                player.getInventory().setItem(slot++, new ItemStack(item));
            }
            Culture child = culture(level).withGenes(culture(level).genes().withMutation(Mutation.LIVELY)).withGiftFrom("Alex");
            for (Strain strain : Strain.values()) {
                player.getInventory().setItem(slot, ModItemData.CULTURE.on(ModItems.STARTER_BOWL.get(), strain == Strain.MEADOW ? child : Culture.of(strain, 8)));
                player.getInventory().setItem(slot++ + 9, ModItemData.LOAF.on(ModItems.SOURDOUGH_SLICE.get(), LoafData.of(strain, Maturity.OLD, "", 0L)));
            }
            player.getInventory().setItem(18, new ItemStack(ModItems.STARTER_JAR.get()));
            player.getInventory().setItem(19, raw(LoafData.DEFAULT, true));
            player.getInventory().setItem(20, new ItemStack(ModItems.DOUGH_BLOB_SPAWN_EGG.get()));
            player.getInventory().setItem(22, ModItemData.LOAF.on(ModItems.SOURDOUGH_PANCAKES.get(), LoafData.of(Strain.EMBER, Maturity.OLD, "Cinder", 0L)));
            player.getInventory().setItem(21, ModItemData.STENCIL.on(ModItems.SCORING_STENCIL.get(), ScorePattern.PRESETS[2]));
        }));
        // By then all messages about new recipes are gone.
        step(120, "open inventory", () -> PlaytestMc.openScreen(mc, new InventoryScreen(mc.player)));
        for (Map.Entry<Integer, String> tooltip : List.of(Map.entry(0, "6_jar_tooltip"), Map.entry(1, "7_bread_tooltip"), Map.entry(5, "8_bowl_tooltip"), Map.entry(13, "9_pancakes_tooltip"))) {
            step(5, "hover " + tooltip.getValue(), () -> hover(mc, tooltip.getKey()));
            shot(10, tooltip.getValue());
        }
        step(5, "close inventory", () -> mc.player.closeContainer());
    }

    /** Leaves some things behind until they are unloaded, then comes back for them. */
    private static void planJourney() {
        BlockPos farLoaf = FAR.east();
        step(5, "fly away", () -> server((level, player) -> {
            player.setGameMode(GameType.SPECTATOR);
            command(level, "tp @p 3000.5 -50 0.5");
        }));
        waitFor("load the land", 400, (level, player) -> level.isLoaded(FAR) && level.getEntitiesOfClass(ServerPlayer.class, new AABB(FAR).inflate(40)).size() == 1);
        step(20, "leave something behind", () -> server((level, player) -> {
            jar(level, FAR, JarContents.starter(TRAVELLER, Optional.of(WorldClock.now(level))));
            level.setBlockAndUpdate(farLoaf, ModBlocks.SOURDOUGH_LOAF.get().defaultBlockState());
            loaf(level, farLoaf).setData(CINDER);
            spawnBlob(level, 3003.5, Y, 11.5, TRAVELLER, 3, 1, "NoAI:1b");
        }));
        step(20, "go home", () -> server((level, player) -> command(level, "tp @p 0.5 -50 0.5")));
        waitFor("until it is unloaded", 2400, (level, player) -> !level.isLoaded(FAR) && farBlobs(level).isEmpty());
        expect("the land is unloaded", (level, player) -> !level.isLoaded(FAR) && farBlobs(level).isEmpty());
        step(20, "go back", () -> server((level, player) -> command(level, "tp @p 3000.5 -50 0.5")));
        // Land can disappear once more right after a teleport, until the game knows that the player stays
        waitFor("stay a while", 100);
        waitFor("load it again", 1200, (level, player) -> level.isLoaded(FAR) && !farBlobs(level).isEmpty());
        expect("everything survived saving and loading", (level, player) -> {
            JarContents contents = jar(level, FAR).contents();
            check(contents.culture().orElseThrow().name().equals("Traveller") && contents.culture().orElseThrow().genes().equals(TRAVELLER.genes()), "jar: " + contents);
            check(loaf(level, farLoaf).data().equals(CINDER), "loaf: " + loaf(level, farLoaf).data());
            DoughBlob blob = farBlobs(level).get(0);
            check(blob.culture().equals(TRAVELLER) && blob.size() == 3, "blob: " + blob.culture() + " " + blob.size());
            return blob.getBbWidth() > 0.3F && blob.getBbWidth() < 1;
        });
    }

    // ------------------------------------------------------------ scene

    private static void buildScene(ServerLevel level, ServerPlayer player) {
        command(level, "time set 6000");
        for (int x = -5; x <= 5; x++) for (int z = 3; z <= 4; z++) level.setBlockAndUpdate(new BlockPos(x, Y - 1, z), Blocks.SPRUCE_PLANKS.defaultBlockState());

        WorldClock now = WorldClock.now(level);
        List<JarContents> jars = new ArrayList<>(List.of(JarContents.water(), JarContents.batter(now, "Alex"),
                starter(Strain.MEADOW, 0, 4, now), starter(Strain.FROST, 0, 3, now), starter(Strain.BOG, 0, 2, now), starter(Strain.EMBER, 0, 4, now),
                starter(Strain.MEADOW, Config.hungryTicks(), 3, now), starter(Strain.MEADOW, Config.sourTicks(), 3, now), starter(Strain.MEADOW, 0, 3, now)));
        level.setBlockAndUpdate(new BlockPos(-5, Y - 1, 4), Blocks.PACKED_ICE.defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(4, Y, 4), ModBlocks.STARTER_JAR.get().defaultBlockState());
        for (int i = 0; i < jars.size(); i++) jar(level, new BlockPos(3 - i, Y, 4), jars.get(i));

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
        command(level, "tp @p 0.5 " + (Y + 2) + " 0.2"); // Flying ends on the ground
    }

    private static JarContents starter(Strain strain, long hunger, int fill, WorldClock now) {
        return new JarContents(JarContents.Stage.STARTER, Optional.of(Culture.of(strain, 0)), hunger, fill, Optional.of(now), "");
    }

    private static void loaf(ServerLevel level, int x, BlockState state, Strain strain, long pattern) {
        BlockPos pos = new BlockPos(x, Y, 3);
        level.setBlockAndUpdate(pos, state);
        loaf(level, pos).setData(LoafData.of(strain, Maturity.YOUNG, "", pattern));
    }

    private static void spawnBlob(ServerLevel level, double x, double y, double z, Culture culture, int size, int meals, String more) {
        String saved = Culture.CODEC.encodeStart(NbtOps.INSTANCE, culture).result().orElseThrow().toString();
        command(level, "summon startersdelight:dough_blob " + x + " " + y + " " + z
                + " {Rotation:[180f,0f],culture:" + saved + ",size:" + size + ",meals:" + meals + "," + more + "}");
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

    private static void shot(int waitTicks, String name) {
        step(waitTicks, "screenshot " + name, () -> PlaytestMc.screenshot(Minecraft.getInstance(), name + ".png", message -> LOGGER.info(message.getString())));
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
        server.submit(() -> action.run(server.overworld(), server.getPlayerList().getPlayers().get(0))).join();
    }

    private static void command(ServerLevel level, String command) {
        level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static void look(double x, double y, double z, float yaw, float pitch) {
        String command = "tp @p " + x + " " + y + " " + z + " " + yaw + " " + pitch;
        // Flying ends on the ground, so start again in the air and go back to where that was.
        step(5, "move camera", () -> server((level, player) -> {
            command(level, command);
            player.getAbilities().flying = player.getAbilities().mayfly;
            player.onUpdateAbilities();
        }));
        step(5, "hold camera", () -> server((level, player) -> command(level, command)));
    }

    /** Puts an item into the main hand and right-clicks a block with it, through the normal client code. */
    private static void useWith(String name, ItemStack stack, BlockPos pos) {
        hold(name, stack);
        step(5, name, () -> click(pos));
    }

    private static void hold(String name, ItemStack stack) {
        step(5, "hold: " + name, () -> server((level, player) -> player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy())));
    }

    private static void click(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
    }

    private static void interactWith(String name, ItemStack stack) {
        hold(name, stack);
        step(5, name, Playtest::interact);
    }

    private static void interact() {
        Minecraft mc = Minecraft.getInstance();
        PlaytestMc.interact(mc, mc.level.getEntitiesOfClass(DoughBlob.class, mc.player.getBoundingBox().inflate(4)).get(0));
    }

    /** One item takes the smallest grid, more than four take a crafting table. */
    private static void craft(String name, ItemStack expected, ItemStack... ingredients) {
        step(1, "check: craft " + name, () -> server((level, player) -> {
            ItemStack made = PlaytestMc.craft(level, ingredients.length == 1 ? 1 : ingredients.length <= 4 ? 2 : 3, List.of(ingredients));
            check(ItemStack.matches(made, expected), "crafted " + made + " " + ModItemData.LOAF.get(made) + " instead of " + expected + " " + ModItemData.LOAF.get(expected));
        }));
    }

    private static void passTime(String name, long ticks) {
        step(5, name, () -> server((level, player) -> command(level, "time add " + ticks)));
        waitFor("settle", 25);
    }

    private static void expect(String name, ServerCheck condition) {
        step(5, "check: " + name, () -> server((level, player) -> {
            try {
                check(condition.test(level, player), name);
            } catch (RuntimeException problem) {
                LOGGER.info("time {}, player at {}", level.getGameTime(), player.position());
                for (Entity entity : level.getEntities((Entity) null, new AABB(JAR).inflate(24))) {
                    LOGGER.info("{} at {}, on ground {}, age {}, ticking chunk {}", entity, entity.position(), entity.onGround(), entity.tickCount, level.isPositionEntityTicking(entity.blockPosition()));
                    if (entity instanceof ItemEntity item) LOGGER.info("    that is {}", item.getItem());
                }
                throw problem;
            }
        }));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
        passed++;
    }

    private static void press(String key) {
        Screen screen = PlaytestMc.screen(Minecraft.getInstance());
        PlaytestMc.press(screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
                .filter(button -> button.getMessage().getString().equals(Component.translatable(key).getString())).findFirst().orElseThrow());
    }

    private static void hover(Minecraft mc, int slot) {
        double scale = mc.getWindow().getGuiScale();
        double x = ((mc.getWindow().getGuiScaledWidth() - 176) / 2.0 + 16 + 18 * (slot % 9)) * scale;
        double y = ((mc.getWindow().getGuiScaledHeight() - 166) / 2.0 + 92 + 18 * (slot / 9)) * scale;
        // The virtual display has no real mouse, so tell the game directly.
        try {
            for (Map.Entry<String, Double> entry : Map.of("xpos", x, "ypos", y).entrySet()) {
                var field = net.minecraft.client.MouseHandler.class.getDeclaredField(entry.getKey());
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, entry.getValue());
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------ things to look at

    private static boolean withEmi() {
        try {
            Class.forName("dev.emi.emi.api.EmiApi", false, Playtest.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static boolean withFarmersDelight() {
        return item("farmersdelight:wheat_dough") != null;
    }

    private static Item item(String id) {
        for (Item item : BuiltInRegistries.ITEM) if (String.valueOf(BuiltInRegistries.ITEM.getKey(item)).equals(id)) return item;
        return null;
    }

    private static ItemStack carvingTool() {
        return new ItemStack(withFarmersDelight() ? item("farmersdelight:iron_knife") : Items.SHEARS);
    }

    private static ItemStack raw(LoafData data, boolean risen) {
        ItemStack loaf = ModItemData.LOAF.on(ModItems.RAW_LOAF.get(), data);
        if (risen) ModItemData.RISEN.set(loaf, Unit.INSTANCE);
        return loaf;
    }

    private static ItemStack frosty() {
        ItemStack scoop = ModItemData.CULTURE.on(ModItems.STARTER_BOWL.get(), Culture.of(Strain.FROST, 20).withName("Frosty"));
        ModItemData.SCOOPED_BY.set(scoop, "Alex");
        return scoop;
    }

    private static void eat(ServerLevel level, ServerPlayer player, LoafData bread) {
        ModItemData.LOAF.on(ModItems.SOURDOUGH_SLICE.get(), bread).finishUsingItem(level, player);
    }

    private static MobEffectInstance effect(ServerPlayer player, String name) {
        return player.getActiveEffects().stream().filter(effect -> effect.getDescriptionId().equals("effect." + name)).findFirst().orElse(null);
    }

    private static int duration(ServerPlayer player, String name) {
        MobEffectInstance effect = effect(player, name);
        return effect == null ? 0 : effect.getDuration();
    }

    /** Finds an item in the player's inventory or lying around nearby. */
    private static ItemStack find(ServerLevel level, ServerPlayer player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) return player.getInventory().getItem(slot);
        }
        return level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6), entity -> entity.getItem().is(item))
                .stream().findFirst().map(ItemEntity::getItem).orElseThrow(() -> new IllegalStateException("cannot find " + item));
    }

    private static List<ItemStack> drops(ServerLevel level, BlockPos pos) {
        return Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY);
    }

    private static void clearItems(ServerLevel level) {
        level.getEntitiesOfClass(ItemEntity.class, new AABB(JAR).inflate(16)).forEach(ItemEntity::discard);
    }

    private static List<ItemEntity> cinders(ServerLevel level) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(CAMPFIRE).inflate(5), item -> item.getItem().is(ModItems.SOURDOUGH_LOAF.get()));
    }

    /** Equal items that lie close to each other become one stack, so count what is in them. */
    private static int count(List<ItemEntity> items) {
        return items.stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    private static List<ItemEntity> pancakes(ServerLevel level) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(CAMPFIRE).inflate(5), item -> item.getItem().is(ModItems.SOURDOUGH_PANCAKES.get()));
    }

    private static List<ItemEntity> cinderSlices(ServerLevel level) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(BOARD).inflate(5), item -> item.getItem().is(ModItems.SOURDOUGH_SLICE.get())
                && ModItemData.LOAF.getOr(item.getItem(), LoafData.DEFAULT).starterName().equals("Cinder"));
    }

    private static Mood mood(ServerLevel level) {
        return level.getBlockState(JAR).getValue(StarterJarBlock.MOOD);
    }

    private static StarterJarBlockEntity jar(ServerLevel level, BlockPos pos) {
        return (StarterJarBlockEntity) level.getBlockEntity(pos);
    }

    private static void jar(ServerLevel level, BlockPos pos, JarContents contents) {
        level.setBlockAndUpdate(pos, ModBlocks.STARTER_JAR.get().defaultBlockState());
        jar(level, pos).setContents(contents);
    }

    private static LoafBlockEntity loaf(ServerLevel level, BlockPos pos) {
        return (LoafBlockEntity) level.getBlockEntity(pos);
    }

    private static Container furnace(ServerLevel level) {
        return (Container) level.getBlockEntity(FURNACE);
    }

    private static Culture culture(ServerLevel level) {
        return jar(level, JAR).contents().culture().orElseThrow();
    }

    private static List<DoughBlob> blobs(ServerLevel level) {
        return level.getEntitiesOfClass(DoughBlob.class, new AABB(JAR).inflate(24), DoughBlob::isAlive);
    }

    private static List<DoughBlob> farBlobs(ServerLevel level) {
        return level.getEntitiesOfClass(DoughBlob.class, new AABB(FAR).inflate(24), DoughBlob::isAlive);
    }

    private static DoughBlob blob(ServerLevel level) {
        return blobs(level).get(0);
    }
}
