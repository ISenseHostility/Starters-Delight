package dev.startersdelight.playtest;

import dev.startersdelight.compat.Mc;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.jetbrains.annotations.Nullable;

/** What the playtest needs from the game and differs between Minecraft versions. */
final class PlaytestMc {
    private PlaytestMc() {}

    static boolean isAtTitleScreen(Minecraft mc) {
        return screen(mc) instanceof TitleScreen && mc.getOverlay() == null;
    }

    static Screen screen(Minecraft mc) {
        return mc.screen;
    }

    static void openScreen(Minecraft mc, @Nullable Screen screen) {
        mc.setScreen(screen);
    }

    static void screenshot(Minecraft mc, String file, Consumer<Component> done) {
        Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), done);
    }

    /** A flat, peaceful world in creative mode. */
    static void createWorld(Minecraft mc, String name) {
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(1L, false, false), registries -> registries
                .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
    }

    static void press(AbstractButton button) {
        button.onPress();
    }

    static void interact(Minecraft mc, Entity target) {
        mc.gameMode.interact(mc.player, target, InteractionHand.MAIN_HAND);
    }

    static ItemStack waterBottle() {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
    }

    static ItemStack craft(ServerLevel level, int size, List<ItemStack> items) {
        CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return true;
            }
        }, size, size);
        for (int slot = 0; slot < items.size(); slot++) grid.setItem(slot, items.get(slot));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(recipe -> recipe.assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    static boolean hasAdvancement(ServerPlayer player, String name) {
        return player.getAdvancements().getOrStartProgress(player.getServer().getAdvancements().getAdvancement(Mc.id(name))).isDone();
    }
}
