package dev.startersdelight.network;

import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.block.RawLoafBlock;
import dev.startersdelight.culture.ScorePattern;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import vectorwing.farmersdelight.common.tag.ModTags;

/** Sent when a player finishes drawing in the scoring screen. */
public record ScoreLoafPayload(BlockPos pos, long pattern) implements CustomPacketPayload {
    public static final Type<ScoreLoafPayload> TYPE = new Type<>(StartersDelight.id("score_loaf"));

    public static final StreamCodec<ByteBuf, ScoreLoafPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ScoreLoafPayload::pos,
            ScorePattern.STREAM_CODEC, ScoreLoafPayload::pattern,
            ScoreLoafPayload::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, (payload, context) -> payload.apply(context.player()));
    }

    /** Never trusts the client: distance, build rights, knife and loaf are all checked again. */
    public boolean apply(Player player) {
        Level level = player.level();
        if (pattern == 0L || !level.isLoaded(pos) || !player.canInteractWithBlock(pos, 1.0) || !player.mayInteract(level, pos)) return false;

        InteractionHand hand = knifeHand(player);
        BlockState state = level.getBlockState(pos);
        if (hand == null || !(state.getBlock() instanceof RawLoafBlock) || !RawLoafBlock.isRisen(state)) return false;
        if (!(level.getBlockEntity(pos) instanceof LoafBlockEntity loaf) || loaf.data().isScored()) return false;

        RawLoafBlock.score(level, pos, loaf, pattern);
        player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        return true;
    }

    private static InteractionHand knifeHand(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(ModTags.Items.KNIVES)) return hand;
        }
        return null;
    }

    @Override
    public Type<ScoreLoafPayload> type() {
        return TYPE;
    }
}
