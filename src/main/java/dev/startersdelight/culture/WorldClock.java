package dev.startersdelight.culture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;

/**
 * A moment in world time. Both clocks are kept because each misses something: only day time moves when players sleep,
 * and only game time moves when the daylight cycle is frozen or somebody sets the time back.
 */
public record WorldClock(long dayTime, long gameTime) {
    public static final Codec<WorldClock> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.LONG.fieldOf("day_time").forGetter(WorldClock::dayTime),
            Codec.LONG.fieldOf("game_time").forGetter(WorldClock::gameTime)
    ).apply(i, WorldClock::new));

    public static final StreamCodec<ByteBuf, WorldClock> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, WorldClock::dayTime,
            ByteBufCodecs.VAR_LONG, WorldClock::gameTime,
            WorldClock::new);

    public static WorldClock now(Level level) {
        return new WorldClock(level.getDayTime(), level.getGameTime());
    }

    public long ticksUntil(WorldClock later) {
        return Math.max(0, Math.max(later.dayTime - dayTime, later.gameTime - gameTime));
    }

    public WorldClock minus(long ticks) {
        return new WorldClock(dayTime - ticks, gameTime - ticks);
    }
}
