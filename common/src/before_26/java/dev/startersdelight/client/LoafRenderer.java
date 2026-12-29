package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.startersdelight.block.LoafBlock;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.compat.Mc;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the carved pattern on top of a loaf. The loaf itself is an ordinary block model. */
public class LoafRenderer implements BlockEntityRenderer<LoafBlockEntity> {
    private static final Material RAW = new Material(InventoryMenu.BLOCK_ATLAS, Mc.id("block/score_raw"));
    private static final Material BAKED = new Material(InventoryMenu.BLOCK_ATLAS, Mc.id("block/score_baked"));

    public LoafRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(LoafBlockEntity loaf, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        long pattern = loaf.data().pattern();
        if (pattern == 0L) return;
        BlockState state = loaf.getBlockState();
        Material material = PatternPixels.isBaked(state) ? BAKED : RAW;
        TextureAtlasSprite sprite = material.sprite();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(material.atlasLocation()));
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.getValue(LoafBlock.FACING).toYRot()));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        PoseStack.Pose pose = poseStack.last();
        PatternPixels.forEach(pattern, PatternPixels.cutEdge(state), (x, z) -> PatternPixels.corners(x, z,
                (cornerX, cornerZ, u, v) -> Drawing.vertexFacingUp(consumer, pose, cornerX, PatternPixels.TOP, cornerZ, Drawing.u(sprite, u), Drawing.v(sprite, v), light, overlay)));
        poseStack.popPose();
    }
}
