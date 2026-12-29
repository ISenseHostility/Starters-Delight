package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.startersdelight.block.LoafBlock;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.compat.Mc;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/** Draws the carved pattern on top of a loaf. The loaf itself is an ordinary block model. */
public class LoafRenderer implements BlockEntityRenderer<LoafBlockEntity, LoafRenderer.State> {
    private static final SpriteId RAW = new SpriteId(TextureAtlas.LOCATION_BLOCKS, Mc.id("block/score_raw"));
    private static final SpriteId BAKED = new SpriteId(TextureAtlas.LOCATION_BLOCKS, Mc.id("block/score_baked"));

    private final SpriteGetter sprites;

    public LoafRenderer(BlockEntityRendererProvider.Context context) {
        sprites = context.sprites();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LoafBlockEntity loaf, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(loaf, state, partialTick, camera, breaking);
        BlockState block = loaf.getBlockState();
        state.pattern = loaf.data().pattern();
        state.baked = PatternPixels.isBaked(block);
        state.cutEdge = PatternPixels.cutEdge(block);
        state.angle = 180.0F - block.getValue(LoafBlock.FACING).toYRot();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.pattern == 0L) return;
        TextureAtlasSprite sprite = sprites.get(state.baked ? BAKED : RAW);
        long pattern = state.pattern;
        int cutEdge = state.cutEdge;
        int light = state.lightCoords;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(new Matrix4f().rotationY(state.angle * Mth.DEG_TO_RAD));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TextureAtlas.LOCATION_BLOCKS), (pose, consumer) ->
                PatternPixels.forEach(pattern, cutEdge, (x, z) -> PatternPixels.corners(x, z, (cornerX, cornerZ, u, v) ->
                        consumer.addVertex(pose, cornerX, PatternPixels.TOP, cornerZ).setColor(-1).setUv(sprite.getU(u), sprite.getV(v))
                                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0))));
        poseStack.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private long pattern;
        private boolean baked;
        private int cutEdge;
        private float angle;
    }
}
