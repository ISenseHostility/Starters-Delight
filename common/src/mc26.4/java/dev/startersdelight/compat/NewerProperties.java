package dev.startersdelight.compat;

import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** The parts of {@link Mc} that differ between the 26.x versions. */
final class NewerProperties {
    private NewerProperties() {}

    static BlockBehaviour.Properties block(BlockBehaviour.Properties properties, BlockSound sound) {
        return properties.sound(switch (sound) {
            case GLASS -> BlockSoundSets.GLASS;
            case SLIME -> BlockSoundSets.SLIME_BLOCK;
            case WOOL -> BlockSoundSets.WOOL;
        }).pushReaction(PushReaction.POPPED);
    }

    static Item spawnEgg(EntityType<? extends Mob> type, Item.Properties properties) {
        return new SpawnEggItem(properties.spawns(type).dispensed(DispenseBehaviorIds.SPAWN_EGG));
    }

    static void drop(Player player, ItemStack stack) {
        player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    static void protect(Entity entity) {
        entity.setPermanentlyInvulnerable(true);
    }
}
