package dev.startersdelight.test;

import dev.startersdelight.Config;
import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.block.StarterJarBlock;
import dev.startersdelight.block.StarterJarBlockEntity;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.LoafData;
import dev.startersdelight.culture.Maturity;
import dev.startersdelight.culture.ScorePattern;
import dev.startersdelight.culture.Strain;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.effect.StrainTraits;
import dev.startersdelight.network.ScoreLoafPayload;
import dev.startersdelight.registry.ModBlocks;
import dev.startersdelight.registry.ModDataComponents;
import dev.startersdelight.registry.ModItems;
import dev.startersdelight.registry.ModMobEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vectorwing.farmersdelight.common.block.entity.StoveBlockEntity;
import vectorwing.farmersdelight.common.registry.ModEffects;

@GameTestHolder("startersdelight_test")
@PrefixGameTestTemplate(false)
public class StartersDelightGameTests {
    private static final String TEMPLATE = "platform";
    private static final BlockPos POS = new BlockPos(2, 1, 2);
    private static final long DAY = Config.TICKS_PER_DAY;
    private static final long HEART = ScorePattern.PRESETS[3];

    // ------------------------------------------------------------ the starter

    /** The whole path a player takes, using real clicks: water, flour, wait, name, feed, scoop, share. */
    @GameTest(template = TEMPLATE)
    public static void catchNameFeedAndShare(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.STARTER_JAR.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        give(player, new ItemStack(ModItems.FLOUR.get(), 5));
        helper.useBlock(POS, player);
        check(jar(helper).mood() == Mood.EMPTY && held(player).getCount() == 5, "flour must not go into a dry jar");

        give(player, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        helper.useBlock(POS, player);
        check(held(player).is(Items.GLASS_BOTTLE), "the bottle must come back");
        checkMood(helper, Mood.WATER);

        give(player, new ItemStack(ModItems.FLOUR.get(), 5));
        helper.useBlock(POS, player);
        checkMood(helper, Mood.BATTER);
        check(held(player).getCount() == 4, "mixing takes one flour");

        pass(jar(helper), Config.catchTicks() - 100);
        checkMood(helper, Mood.BATTER);
        pass(jar(helper), 200);
        checkMood(helper, Mood.HAPPY);
        Culture caught = culture(helper);
        ServerLevel level = helper.getLevel();
        check(caught.genes().main() == Strain.forBiome(level.getBiome(helper.absolutePos(POS))), "strain must match the biome");
        check(caught.lineage().caughtBy().equals(player.getGameProfile().getName()), "must remember who caught it");
        check(caught.lineage().origin().isPresent(), "must remember where it was caught");

        ItemStack nameTag = new ItemStack(Items.NAME_TAG);
        nameTag.set(DataComponents.CUSTOM_NAME, Component.literal("Bubbles"));
        give(player, nameTag);
        helper.useBlock(POS, player);
        check(culture(helper).name().equals("Bubbles") && held(player).isEmpty(), "name tag must name the starter and be used up");

        give(player, new ItemStack(ModItems.FLOUR.get(), 10));
        for (int i = 0; i < 5; i++) helper.useBlock(POS, player);
        check(jar(helper).contents().fill() == JarContents.MAX_FILL, "feeding must fill the jar");
        check(held(player).getCount() == 8, "a full, happy starter must refuse flour, left: " + held(player).getCount());

        pass(jar(helper), DAY / 2);
        give(player, new ItemStack(Items.BOWL, 8));
        for (int i = 0; i < 5; i++) helper.useBlock(POS, player);
        check(jar(helper).contents().fill() == 1, "one part always stays in the jar");
        check(held(player).getCount() == 5, "three scoops use three bowls");
        ItemStack scoop = player.getInventory().items.stream().filter(s -> s.is(ModItems.STARTER_BOWL.get())).findFirst().orElseThrow();
        check(scoop.getCount() == 3, "scoops from the same day must stack");

        BlockPos second = POS.east();
        helper.setBlock(second, ModBlocks.STARTER_JAR.get());
        StarterJarBlockEntity child = helper.getBlockEntity(second);
        child.setContents(JarContents.batter(WorldClock.now(level), "Somebody"));
        give(player, scoop.copyWithCount(1));
        helper.useBlock(second, player);
        check(child.mood() == Mood.HAPPY && child.contents().culture().orElseThrow().name().equals("Bubbles"), "a scoop must start a new jar");
        check(held(player).is(Items.BOWL), "the bowl must come back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void neglectAndRescue(GameTestHelper helper) {
        placeStarter(helper, Strain.MEADOW, 0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        pass(jar(helper), Config.hungryTicks());
        checkMood(helper, Mood.HUNGRY);
        give(player, new ItemStack(Items.BOWL));
        helper.useBlock(POS, player);
        check(held(player).is(Items.BOWL), "hungry starters do not share");

        pass(jar(helper), 50 * DAY);
        checkMood(helper, Mood.SOUR);
        long age = culture(helper).ageTicks();
        check(Math.abs(age - Config.sourTicks()) < 100, "age must stop when it turns sour, was " + age);

        give(player, new ItemStack(ModItems.FLOUR.get(), 2));
        helper.useBlock(POS, player);
        check(held(player).getCount() == 2, "two flour are not enough for a rescue");
        checkMood(helper, Mood.SOUR);
        give(player, new ItemStack(ModItems.FLOUR.get(), 3));
        helper.useBlock(POS, player);
        check(held(player).isEmpty(), "a rescue takes three flour");
        checkMood(helper, Mood.HAPPY);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void iceKeepsItAsleep(GameTestHelper helper) {
        placeStarter(helper, Strain.MEADOW, 10);
        helper.setBlock(POS.north(), Blocks.PACKED_ICE);
        pass(jar(helper), 100 * DAY);
        checkMood(helper, Mood.ASLEEP);
        check(culture(helper).days() == 10, "a sleeping starter must not age");
        helper.setBlock(POS.north(), Blocks.AIR);
        jar(helper).settle();
        checkMood(helper, Mood.HAPPY);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void jarKeepsEverythingWhenMoved(GameTestHelper helper) {
        placeStarter(helper, Strain.BOG, 40);
        jar(helper).setContents(jar(helper).contents().renamed("Swampy").fed());
        ItemStack drop = onlyDrop(helper, POS);
        check(drop.is(ModItems.STARTER_JAR.get()) && drop.getHoverName().getString().equals("Swampy"), "the item must show the name");

        drop.set(DataComponents.CUSTOM_NAME, Component.literal("Renamed"));
        JarContents packed = drop.get(ModDataComponents.JAR);
        drop.set(ModDataComponents.JAR, new JarContents(packed.stage(), packed.culture(), packed.clock(), packed.fill(),
                packed.updated().map(clock -> clock.minus(2 * DAY)), packed.keeper()));
        helper.setBlock(POS, Blocks.AIR);
        place(helper, drop);

        Culture culture = culture(helper);
        check(culture.genes().main() == Strain.BOG && culture.name().equals("Renamed"), "strain and new name must survive");
        check(culture.days() == 42, "time in a pocket must count, days: " + culture.days());
        check(jar(helper).contents().fill() == 3, "fill level must survive");
        helper.succeed();
    }

    /** Blocks are saved as NBT, so a reload has to give back exactly the same contents. */
    @GameTest(template = TEMPLATE)
    public static void survivesSaveAndLoad(GameTestHelper helper) {
        placeStarter(helper, Strain.EMBER, 12);
        var registries = helper.getLevel().registryAccess();
        StarterJarBlockEntity copy = new StarterJarBlockEntity(BlockPos.ZERO, ModBlocks.STARTER_JAR.get().defaultBlockState());
        copy.loadWithComponents(jar(helper).saveWithFullMetadata(registries), registries);
        check(jar(helper).contents().equals(copy.contents()), "jar changed while saving");

        LoafBlockEntity loaf = placeLoaf(helper, ModBlocks.RAW_LOAF.get(), LoafData.of(Strain.BOG, Maturity.OLD, "Swampy", Long.MIN_VALUE | 5L));
        LoafBlockEntity loafCopy = new LoafBlockEntity(BlockPos.ZERO, ModBlocks.RAW_LOAF.get().defaultBlockState());
        loafCopy.loadWithComponents(loaf.saveWithFullMetadata(registries), registries);
        check(loaf.data().equals(loafCopy.data()), "loaf changed while saving");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void biomesDecideTheStrain(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        checkStrain(biomes.getHolderOrThrow(Biomes.PLAINS), Strain.MEADOW);
        checkStrain(biomes.getHolderOrThrow(Biomes.DESERT), Strain.MEADOW);
        checkStrain(biomes.getHolderOrThrow(Biomes.THE_END), Strain.MEADOW);
        checkStrain(biomes.getHolderOrThrow(Biomes.SWAMP), Strain.BOG);
        checkStrain(biomes.getHolderOrThrow(Biomes.MANGROVE_SWAMP), Strain.BOG);
        for (var cold : List.of(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES, Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS, Biomes.SNOWY_SLOPES,
                Biomes.GROVE, Biomes.SNOWY_TAIGA, Biomes.FROZEN_OCEAN)) {
            checkStrain(biomes.getHolderOrThrow(cold), Strain.FROST);
        }
        for (var hot : List.of(Biomes.NETHER_WASTES, Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST, Biomes.SOUL_SAND_VALLEY, Biomes.BASALT_DELTAS)) {
            checkStrain(biomes.getHolderOrThrow(hot), Strain.EMBER);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------ the bread

    @GameTest(template = TEMPLATE)
    public static void craftingPassesTheStarterOn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Item dough = vectorwing.farmersdelight.common.registry.ModItems.WHEAT_DOUGH.get();
        ItemStack bowl = new ItemStack(ModItems.STARTER_BOWL.get());
        bowl.set(ModDataComponents.CULTURE, Culture.of(Strain.EMBER, 31).withName("Cinder"));
        for (int count = 1; count <= 4; count++) {
            List<ItemStack> grid = new ArrayList<>(List.of(bowl.copy()));
            for (int i = 0; i < 8; i++) grid.add(i < count ? new ItemStack(dough) : ItemStack.EMPTY);
            CraftingInput input = CraftingInput.of(3, 3, grid);
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value();
            ItemStack result = recipe.assemble(input, level.registryAccess());
            check(result.is(ModItems.RAW_LOAF.get()) && result.getCount() == count, count + " dough must make " + count + " loaves");
            check(LoafData.of(Strain.EMBER, Maturity.OLD, "Cinder", 0L).equals(result.get(ModDataComponents.LOAF)), "the loaf must know its starter");
            check(recipe.getRemainingItems(input).stream().filter(s -> s.is(Items.BOWL)).count() == 1, "the bowl must come back");
        }
        for (String id : List.of("flour", "starter_jar", "scoring_stencil")) {
            check(level.getRecipeManager().byKey(dev.startersdelight.StartersDelight.id(id)).isPresent(), "recipe missing: " + id);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void warmthStrainAndIceChangeRising(GameTestHelper helper) {
        LoafBlockEntity normal = placeLoaf(helper, ModBlocks.RAW_LOAF.get(), LoafData.DEFAULT);
        rise(normal, Config.riseTicks() / 4);
        check(near(normal.riseProgress(), 0.25F), "normal speed, was " + normal.riseProgress());

        helper.setBlock(POS.below(), Blocks.MAGMA_BLOCK);
        LoafBlockEntity warm = placeLoaf(helper, ModBlocks.RAW_LOAF.get(), LoafData.DEFAULT);
        rise(warm, Config.riseTicks() / 4);
        check(near(warm.riseProgress(), 0.5F), "warm loaves rise twice as fast, was " + warm.riseProgress());
        check(warm.getBlockState().getValue(RawLoafBlock.RISE) == 1, "half risen must be visible");

        helper.setBlock(POS.below(), Blocks.BLUE_ICE);
        LoafBlockEntity cold = placeLoaf(helper, ModBlocks.RAW_LOAF.get(), LoafData.DEFAULT);
        rise(cold, Config.riseTicks() / 4);
        check(near(cold.riseProgress(), 0.125F), "cold loaves rise half as fast, was " + cold.riseProgress());

        helper.setBlock(POS.below(), Blocks.STONE);
        LoafBlockEntity ember = placeLoaf(helper, ModBlocks.RAW_LOAF.get(), LoafData.of(Strain.EMBER, Maturity.YOUNG, "", 0L));
        check(!onlyDrop(helper, POS).has(ModDataComponents.RISEN), "a flat loaf must not count as risen");
        rise(ember, Config.riseTicks() / 9);
        check(RawLoafBlock.isRisen(helper.getBlockState(POS)), "ember rises ten times as fast");
        check(onlyDrop(helper, POS).has(ModDataComponents.RISEN), "a risen loaf must stay risen when picked up");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void carvingIsCheckedByTheServer(GameTestHelper helper) {
        LoafBlockEntity loaf = placeLoaf(helper, ModBlocks.RAW_LOAF.get(), LoafData.DEFAULT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(POS);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.0);
        ItemStack knife = new ItemStack(vectorwing.farmersdelight.common.registry.ModItems.IRON_KNIFE.get());
        ScoreLoafPayload payload = new ScoreLoafPayload(pos, HEART);

        give(player, knife);
        check(!payload.apply(player), "a flat loaf must refuse");
        helper.setBlock(POS, ModBlocks.RAW_LOAF.get().defaultBlockState().setValue(RawLoafBlock.RISE, RawLoafBlock.FULLY_RISEN));
        loaf = helper.getBlockEntity(POS);
        give(player, new ItemStack(Items.STICK));
        check(!payload.apply(player), "must need a knife");
        give(player, knife);
        check(!new ScoreLoafPayload(pos, 0L).apply(player), "an empty pattern must refuse");
        player.setPos(pos.getX() + 60, pos.getY(), pos.getZ());
        check(!payload.apply(player), "must be in reach");
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() - 1.0);
        check(payload.apply(player) && loaf.data().pattern() == HEART, "must carve");
        check(held(player).getDamageValue() == 1, "carving must wear the knife");
        check(!payload.apply(player), "must not carve twice");

        ItemStack stencil = new ItemStack(ModItems.SCORING_STENCIL.get());
        give(player, stencil);
        helper.useBlock(POS, player);
        check(held(player).getOrDefault(ModDataComponents.STENCIL, 0L) == HEART, "the stencil must copy");
        helper.setBlock(POS, ModBlocks.RAW_LOAF.get().defaultBlockState().setValue(RawLoafBlock.RISE, 0));
        helper.setBlock(POS, ModBlocks.RAW_LOAF.get().defaultBlockState().setValue(RawLoafBlock.RISE, RawLoafBlock.FULLY_RISEN));
        ((LoafBlockEntity) helper.getBlockEntity(POS)).setData(LoafData.DEFAULT);
        helper.useBlock(POS, player);
        check(((LoafBlockEntity) helper.getBlockEntity(POS)).data().pattern() == HEART, "the stencil must carve");
        helper.succeed();
    }

    /** Runs a real furnace and a real Farmer's Delight stove. */
    @GameTest(template = TEMPLATE, timeoutTicks = 900)
    public static void bakingKeepsThePattern(GameTestHelper helper) {
        LoafData data = LoafData.of(Strain.FROST, Maturity.HEIRLOOM, "Snowy", HEART);
        ItemStack flat = new ItemStack(ModItems.RAW_LOAF.get(), 2);
        flat.set(ModDataComponents.LOAF, data);
        ItemStack risen = flat.copy();
        risen.set(ModDataComponents.RISEN, Unit.INSTANCE);
        ServerLevel level = helper.getLevel();
        for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            check(level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(flat), level).isEmpty(), "flat loaves must not bake: " + type);
            check(level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(risen), level).isPresent(), "risen loaves must bake: " + type);
        }

        helper.setBlock(POS, Blocks.FURNACE);
        FurnaceBlockEntity furnace = helper.getBlockEntity(POS);
        furnace.setItem(0, risen.copy());
        furnace.setItem(1, new ItemStack(Items.COAL));

        BlockPos stovePos = new BlockPos(0, 1, 0);
        helper.setBlock(stovePos, vectorwing.farmersdelight.common.registry.ModBlocks.STOVE.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        give(player, risen.copyWithCount(1));
        helper.useBlock(stovePos, player);
        check(held(player).isEmpty() && helper.getBlockEntity(stovePos) instanceof StoveBlockEntity, "the stove must accept the loaf");

        helper.succeedWhen(() -> {
            ItemStack baked = furnace.getItem(2);
            check(baked.is(ModItems.SOURDOUGH_LOAF.get()) && baked.getCount() == 2, "furnace still baking");
            check(data.equals(baked.get(ModDataComponents.LOAF)), "the furnace must keep the loaf data");
            var onStove = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(helper.absolutePos(stovePos)).inflate(2),
                    entity -> entity.getItem().is(ModItems.SOURDOUGH_LOAF.get()));
            check(!onStove.isEmpty(), "stove still baking");
            check(data.equals(onStove.getFirst().getItem().get(ModDataComponents.LOAF)), "the stove must keep the loaf data");
        });
    }

    @GameTest(template = TEMPLATE)
    public static void eatingAndSlicing(GameTestHelper helper) {
        LoafData data = LoafData.of(Strain.MEADOW, Maturity.MATURE, "Bubbles", HEART);
        placeLoaf(helper, ModBlocks.SOURDOUGH_LOAF.get(), data);
        ItemStack whole = onlyDrop(helper, POS);
        check(whole.is(ModItems.SOURDOUGH_LOAF.get()) && data.equals(whole.get(ModDataComponents.LOAF)), "a whole loaf must drop itself");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        helper.useBlock(POS, player);
        check(player.getFoodData().getFoodLevel() == 13, "a slice must feed, level: " + player.getFoodData().getFoodLevel());
        check(player.hasEffect(ModEffects.NOURISHMENT), "meadow must give Nourishment");
        check(helper.getBlockState(POS).getValue(BakedLoafBlock.EATEN) == 1, "one slice must be gone");

        List<ItemStack> rest = drops(helper, POS);
        check(rest.size() == 1 && rest.getFirst().is(ModItems.SOURDOUGH_SLICE.get()) && rest.getFirst().getCount() == 3, "a cut loaf must drop its slices: " + rest);
        check(data.withPattern(0L).equals(rest.getFirst().get(ModDataComponents.LOAF)), "slices know their starter, not the pattern");

        give(player, new ItemStack(vectorwing.farmersdelight.common.registry.ModItems.IRON_KNIFE.get()));
        for (int i = 0; i < 3; i++) helper.useBlock(POS, player);
        helper.assertBlockPresent(Blocks.AIR, POS);
        helper.assertItemEntityCountIs(ModItems.SOURDOUGH_SLICE.get(), POS, 2.0, 3);

        player.getFoodData().setFoodLevel(20);
        placeLoaf(helper, ModBlocks.SOURDOUGH_LOAF.get(), data);
        give(player, ItemStack.EMPTY);
        helper.useBlock(POS, player);
        check(helper.getBlockState(POS).getValue(BakedLoafBlock.EATEN) == 0, "a full player must not eat");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void everyStrainDoesItsJob(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack slice = new ItemStack(ModItems.SOURDOUGH_SLICE.get());
        slice.set(ModDataComponents.LOAF, LoafData.of(Strain.EMBER, Maturity.HEIRLOOM, "", 0L));
        slice.finishUsingItem(helper.getLevel(), player);
        check(player.getEffect(MobEffects.FIRE_RESISTANCE).getDuration() == 24 * 20, "the last slice of a stack must still work, with the heirloom bonus");

        player.setTicksFrozen(100);
        StrainTraits.apply(player, LoafData.of(Strain.FROST, Maturity.YOUNG, "", 0L));
        player.getEffect(ModMobEffects.FROSTPROOF).tick(player, () -> {});
        check(player.getTicksFrozen() == 0, "frostproof must thaw");

        player.addEffect(new MobEffectInstance(MobEffects.POISON, 1000, 1));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1000));
        StrainTraits.apply(player, LoafData.of(Strain.BOG, Maturity.HEIRLOOM, "", 0L));
        MobEffectInstance poison = player.getEffect(MobEffects.POISON);
        check(poison.getDuration() == 400 && poison.getAmplifier() == 1, "bog must cut poison by 60%, left: " + poison.getDuration());
        check(player.getEffect(MobEffects.DIG_SPEED).getDuration() == 1000, "bog must leave good effects alone");
        helper.succeed();
    }

    // ------------------------------------------------------------ helpers

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static boolean near(float actual, float expected) {
        return Math.abs(actual - expected) < 0.01F;
    }

    private static void checkStrain(Holder<Biome> biome, Strain expected) {
        check(Strain.forBiome(biome) == expected, biome.getRegisteredName() + " must give " + expected + " but gave " + Strain.forBiome(biome));
    }

    private static void checkMood(GameTestHelper helper, Mood expected) {
        Mood shown = helper.getBlockState(POS).getValue(StarterJarBlock.MOOD);
        check(shown == expected && jar(helper).mood() == expected, "expected " + expected + " but the block shows " + shown);
    }

    private static StarterJarBlockEntity jar(GameTestHelper helper) {
        return helper.getBlockEntity(POS);
    }

    private static Culture culture(GameTestHelper helper) {
        return jar(helper).contents().culture().orElseThrow();
    }

    private static void placeStarter(GameTestHelper helper, Strain strain, int days) {
        helper.setBlock(POS, ModBlocks.STARTER_JAR.get());
        jar(helper).setContents(JarContents.starter(Culture.of(strain, days), Optional.of(WorldClock.now(helper.getLevel()))));
    }

    /** Pretends the jar was last updated some time ago, then lets it catch up. */
    private static void pass(StarterJarBlockEntity jar, long ticks) {
        JarContents c = jar.contents();
        jar.setContents(new JarContents(c.stage(), c.culture(), c.clock(), c.fill(), c.updated().map(clock -> clock.minus(ticks)), c.keeper()));
        jar.settle();
    }

    private static LoafBlockEntity placeLoaf(GameTestHelper helper, Block block, LoafData data) {
        helper.setBlock(POS, Blocks.AIR);
        helper.setBlock(POS, block);
        LoafBlockEntity loaf = helper.getBlockEntity(POS);
        loaf.setData(data);
        loaf.settleRise();
        return loaf;
    }

    private static void rise(LoafBlockEntity loaf, long ticks) {
        var registries = loaf.getLevel().registryAccess();
        var tag = loaf.saveWithoutMetadata(registries);
        var updated = tag.getCompound("updated");
        updated.putLong("day_time", updated.getLong("day_time") - ticks);
        updated.putLong("game_time", updated.getLong("game_time") - ticks);
        loaf.loadWithComponents(tag, registries);
        loaf.settleRise();
    }

    private static void place(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        give(player, stack);
        helper.placeAt(player, stack, POS.below(), net.minecraft.core.Direction.UP);
    }

    private static List<ItemStack> drops(GameTestHelper helper, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        ServerLevel level = helper.getLevel();
        BlockState state = level.getBlockState(pos);
        return Block.getDrops(state, level, pos, level.getBlockEntity(pos));
    }

    private static ItemStack onlyDrop(GameTestHelper helper, BlockPos relative) {
        List<ItemStack> drops = drops(helper, relative);
        check(drops.size() == 1, "expected one drop but got " + drops);
        return drops.getFirst();
    }

    private static void give(Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
    }

    private static ItemStack held(Player player) {
        return player.getMainHandItem();
    }
}
