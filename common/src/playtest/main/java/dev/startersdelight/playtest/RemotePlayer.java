package dev.startersdelight.playtest;

import com.mojang.blaze3d.platform.InputConstants;
import dev.startersdelight.block.StarterJarBlock;
import dev.startersdelight.entity.DoughBlob;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A player on a real server who does what tools/test_multiplayer.py says. That adds lines to commands.txt in the folder
 * of the game, and every line gets one answer in the log.
 */
final class RemotePlayer {
    private static final Logger LOGGER = LoggerFactory.getLogger("playtest");

    private RemotePlayer() {}

    static void run() throws InterruptedException {
        int done = 0;
        while (true) {
            Thread.sleep(100);
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.player == null || mc.level == null) continue;
            List<String> commands = read(mc.gameDirectory.toPath().resolve("commands.txt"));
            for (; done < commands.size(); done++) {
                String[] words = commands.get(done).split(" ");
                String answer = CompletableFuture.supplyAsync(() -> {
                    try {
                        return act(mc, words);
                    } catch (RuntimeException e) {
                        LOGGER.error("Command failed", e);
                        return "ERROR " + e;
                    }
                }, mc).join();
                LOGGER.info("ANSWER {} {}", done, answer);
            }
        }
    }

    /** Only complete lines. The last one may still be on its way. */
    private static List<String> read(Path file) {
        try {
            if (!Files.exists(file)) return List.of();
            String text = Files.readString(file);
            return text.substring(0, text.lastIndexOf('\n') + 1).lines().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static String act(Minecraft mc, String[] words) {
        switch (words[0]) {
            case "hello" -> {
                return mc.player.getScoreboardName();
            }
            case "use" -> {
                BlockPos pos = pos(words);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
            }
            case "interact" -> PlaytestMc.interact(mc, mc.level.getEntitiesOfClass(DoughBlob.class, mc.player.getBoundingBox().inflate(4)).get(0));
            case "drop" -> KeyMapping.click(InputConstants.getKey("key.keyboard.q"));
            case "press" -> {
                Screen screen = PlaytestMc.screen(mc);
                PlaytestMc.press(screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast)
                        .filter(button -> button.getMessage().getString().equals(Component.translatable(words[1]).getString())).findFirst().orElseThrow());
            }
            case "screen" -> {
                Screen screen = PlaytestMc.screen(mc);
                return screen == null ? "none" : screen.getClass().getSimpleName();
            }
            case "mood" -> {
                BlockState state = mc.level.getBlockState(pos(words));
                return state.hasProperty(StarterJarBlock.MOOD) ? state.getValue(StarterJarBlock.MOOD).getSerializedName() : state.toString();
            }
            case "tooltip" -> {
                ItemStack stack = mc.player.getInventory().getItem(Integer.parseInt(words[1]));
                return Screen.getTooltipFromItem(mc, stack).stream().map(Component::getString).collect(Collectors.joining(" | "));
            }
            case "screenshot" -> PlaytestMc.screenshot(mc, words[1] + ".png", message -> {});
            case "quit" -> mc.stop();
            default -> throw new IllegalArgumentException(words[0]);
        }
        return "ok";
    }

    private static BlockPos pos(String[] words) {
        return new BlockPos(Integer.parseInt(words[1]), Integer.parseInt(words[2]), Integer.parseInt(words[3]));
    }
}
