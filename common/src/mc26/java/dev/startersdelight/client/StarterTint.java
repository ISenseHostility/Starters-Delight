package dev.startersdelight.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Colors an item by the starter in it, for item definitions: {"type": "startersdelight:starter", "part": "jar"}. */
public record StarterTint(Part part) implements ItemTintSource {
    public static final MapCodec<StarterTint> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Part.CODEC.fieldOf("part").forGetter(StarterTint::part)).apply(instance, StarterTint::new));

    @Override
    public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
        return switch (part) {
            case JAR -> Tints.jarItem(stack, 0);
            case CLOTH -> Tints.jarItem(stack, 1);
            case BOWL -> Tints.bowlItem(stack, 1);
            case RAW_LOAF -> Tints.rawLoafItem(stack, 0);
            case LOAF -> Tints.loafItem(stack, 0);
        };
    }

    @Override
    public MapCodec<StarterTint> type() {
        return CODEC;
    }

    public enum Part implements StringRepresentable {
        JAR("jar"), CLOTH("cloth"), BOWL("bowl"), RAW_LOAF("raw_loaf"), LOAF("loaf");

        private static final Codec<Part> CODEC = StringRepresentable.fromEnum(Part::values);

        private final String name;

        Part(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
