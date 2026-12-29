package dev.startersdelight.playtest;

import dev.startersdelight.compat.Mc;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/** What the playtest needs from the game and differs between Minecraft versions. */
final class PlaytestMc {
    private PlaytestMc() {}

    static boolean isAtTitleScreen(Minecraft mc) {
        return screen(mc) instanceof TitleScreen && mc.gui.overlay() == null;
    }

    static Screen screen(Minecraft mc) {
        return mc.gui.screen();
    }

    static void openScreen(Minecraft mc, @Nullable Screen screen) {
        mc.gui.setScreen(screen);
    }

    static void screenshot(Minecraft mc, String file, Consumer<Component> done) {
        Screenshot.grab(mc.gameDirectory, file, mc.gameRenderer.mainRenderTarget(), 1, done);
    }

    /** A flat, peaceful world in creative mode. */
    static void createWorld(Minecraft mc, String name) {
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(1L, false, false), registries -> registries
                .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), screen(mc));
    }

    static void press(AbstractButton button) {
        button.onPress(new KeyEvent(0, 0, 0, false));
    }

    static void interact(Minecraft mc, Entity target) {
        mc.gameMode.interact(mc.player, target, new EntityHitResult(target), InteractionHand.MAIN_HAND);
    }

    static ItemStack waterBottle() {
        return PotionContents.createItemStack(Items.POTION, Potions.WATER);
    }

    static ItemStack craft(ServerLevel level, int size, List<ItemStack> items) {
        List<ItemStack> filled = new ArrayList<>(items);
        while (filled.size() < size * size) filled.add(ItemStack.EMPTY);
        CraftingInput grid = CraftingInput.of(size, size, filled);
        return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level).map(recipe -> recipe.value().assemble(grid)).orElse(ItemStack.EMPTY);
    }

    static boolean hasAdvancement(ServerPlayer player, String name) {
        return player.getAdvancements().getOrStartProgress(player.level().getServer().getAdvancements().get(Mc.id(name))).isDone();
    }
}
