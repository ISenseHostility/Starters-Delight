package dev.startersdelight.network;

import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Sent when a player finishes drawing in the scoring screen. */
public record ScoreLoaf(BlockPos pos, long pattern) {
    public void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(pos);
        buffer.writeLong(pattern);
    }

    public static ScoreLoaf read(FriendlyByteBuf buffer) {
        return new ScoreLoaf(buffer.readBlockPos(), buffer.readLong());
    }

    /** Never trusts the client: distance, build rights, knife and loaf are all checked again. */
    public boolean apply(Player player) {
        Level level = player.level();
        if (pattern == 0L || !level.isLoaded(pos) || !Mc.canReach(player, pos) || !level.mayInteract(player, pos)) return false;
        InteractionHand hand = knifeHand(player);
        BlockState state = level.getBlockState(pos);
        if (hand == null || !(state.getBlock() instanceof RawLoafBlock) || !RawLoafBlock.isRisen(state)) return false;
        if (!(level.getBlockEntity(pos) instanceof LoafBlockEntity loaf) || loaf.data().isScored()) return false;
        RawLoafBlock.score(level, pos, loaf, pattern);
        Mc.damageHeldItem(player, hand);
        return true;
    }

    @Nullable
    private static InteractionHand knifeHand(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(ModTags.CARVING_TOOLS)) return hand;
        }
        return null;
    }
}
