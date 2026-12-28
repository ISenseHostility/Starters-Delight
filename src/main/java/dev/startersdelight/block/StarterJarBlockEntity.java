package dev.startersdelight.block;

import dev.startersdelight.Config;
import dev.startersdelight.culture.Culture;
import dev.startersdelight.culture.JarContents;
import dev.startersdelight.culture.JarContents.Mood;
import dev.startersdelight.culture.JarContents.Stage;
import dev.startersdelight.culture.Strain;
import dev.startersdelight.culture.WorldClock;
import dev.startersdelight.registry.ModBlockEntities;
import dev.startersdelight.registry.ModDataComponents;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class StarterJarBlockEntity extends BlockEntity {
    private static final int UPDATE_INTERVAL = 20;

    @Nullable
    private JarContents contents;

    public StarterJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STARTER_JAR.get(), pos, state);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, StarterJarBlockEntity jar) {
        if ((level.getGameTime() + pos.asLong()) % UPDATE_INTERVAL == 0) jar.settle();
    }

    @Nullable
    public JarContents contents() {
        return contents;
    }

    public void setContents(@Nullable JarContents newContents) {
        contents = newContents;
        refresh();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public Mood mood() {
        return contents == null ? Mood.EMPTY : contents.mood(isAsleep());
    }

    private boolean isAsleep() {
        return level != null && Surroundings.isIced(level, worldPosition);
    }

    /** Catches up with everything that happened since the last update. */
    public void settle() {
        if (level == null || contents == null) return;
        contents = contents.advance(WorldClock.now(level), isAsleep());
        if (contents.readyToCatch()) {
            Holder<Biome> biome = level.getBiome(worldPosition);
            setContents(contents.caught(Strain.forBiome(biome), biome.unwrapKey().map(ResourceKey::location)));
        } else {
            refresh();
        }
    }

    /** Time spent in a pocket counts as awake, even if the jar is now put down on ice. */
    void onPlaced() {
        if (level == null || contents == null) return;
        setContents(contents.advance(WorldClock.now(level), false));
    }

    private void refresh() {
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        BlockState wanted = state.setValue(StarterJarBlock.MOOD, mood())
                .setValue(StarterJarBlock.FILL, contents == null ? 1 : contents.fill());
        if (wanted != state) level.setBlock(worldPosition, wanted, Block.UPDATE_ALL);
    }

    public Component displayName() {
        return contents == null ? Component.empty() : contents.culture().map(Culture::displayName).orElse(Component.empty());
    }

    /** One line about how the jar is doing, for the action bar. */
    Component describe() {
        Mood mood = mood();
        if (contents == null || contents.stage() == Stage.WATER) {
            return Component.translatable("message.startersdelight.status." + mood.getSerializedName());
        }
        if (contents.stage() == Stage.BATTER) {
            long percent = Config.catchTicks() == 0 ? 100 : Math.min(99, 100 * contents.clock() / Config.catchTicks());
            return Component.translatable("message.startersdelight.status.batter", percent);
        }
        Culture culture = contents.culture().orElseThrow();
        return Component.translatable("message.startersdelight.status." + mood.getSerializedName(),
                culture.displayName(), culture.days(), culture.strain().displayName());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents = tag.contains("contents")
                ? JarContents.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("contents")).result().orElse(null)
                : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (contents != null) {
            tag.put("contents", JarContents.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), contents).getOrThrow());
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        contents = input.get(ModDataComponents.JAR);
        Component customName = input.get(DataComponents.CUSTOM_NAME);
        if (contents != null) contents = contents.renamed(customName == null ? "" : customName.getString());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (contents == null) return;
        builder.set(ModDataComponents.JAR, contents.forCarrying());
        contents.culture().map(Culture::name).filter(name -> !name.isEmpty())
                .ifPresent(name -> builder.set(DataComponents.CUSTOM_NAME, Component.literal(name)));
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("contents");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        super.onDataPacket(connection, packet, registries);
        // The strain tints the model, so the chunk has to be drawn again once the data is here.
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }

    public Optional<Strain> strain() {
        return contents == null ? Optional.empty() : contents.culture().map(Culture::strain);
    }
}
