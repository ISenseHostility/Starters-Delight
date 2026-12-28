package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.block.BakedLoafBlock;
import dev.startersdelight.block.LoafBlock;
import dev.startersdelight.block.LoafBlockEntity;
import dev.startersdelight.culture.ScorePattern;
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
    private static final Material RAW = new Material(InventoryMenu.BLOCK_ATLAS, StartersDelight.id("block/score_raw"));
    private static final Material BAKED = new Material(InventoryMenu.BLOCK_ATLAS, StartersDelight.id("block/score_baked"));
    private static final float PIXEL = 1.0F / 16.0F;
    private static final float TOP = 8 * PIXEL + 0.002F;
    /** The canvas covers pixels 4 to 12 of the block. */
    private static final int MAX = 12;

    public LoafRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(LoafBlockEntity loaf, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        long pattern = loaf.data().pattern();
        if (pattern == 0L) return;
        BlockState state = loaf.getBlockState();
        boolean baked = state.getBlock() instanceof BakedLoafBlock;
        int cutEdge = baked ? BakedLoafBlock.cutEdge(state.getValue(BakedLoafBlock.EATEN)) : 0;
        Material material = baked ? BAKED : RAW;
        TextureAtlasSprite sprite = material.sprite();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(material.atlasLocation()));

        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.getValue(LoafBlock.FACING).toYRot()));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        PoseStack.Pose pose = poseStack.last();
        for (int row = 0; row < ScorePattern.SIZE; row++) {
            for (int column = 0; column < ScorePattern.SIZE; column++) {
                // The player looks south at a north-facing loaf: up is +z and left is +x.
                int x = MAX - 1 - column;
                int z = MAX - 1 - row;
                if (x >= cutEdge && ScorePattern.get(pattern, row, column)) drawPixel(consumer, pose, sprite, x, z, light, overlay);
            }
        }
        poseStack.popPose();
    }

    private static void drawPixel(VertexConsumer consumer, PoseStack.Pose pose, TextureAtlasSprite sprite, int x, int z, int light, int overlay) {
        float x0 = x * PIXEL;
        float x1 = x0 + PIXEL;
        float z0 = z * PIXEL;
        float z1 = z0 + PIXEL;
        // Stay inside the texture pixel to avoid bleeding.
        float u0 = sprite.getU((x + 0.1F) * PIXEL);
        float u1 = sprite.getU((x + 0.9F) * PIXEL);
        float v0 = sprite.getV((z + 0.1F) * PIXEL);
        float v1 = sprite.getV((z + 0.9F) * PIXEL);
        vertex(consumer, pose, x0, z0, u0, v0, light, overlay);
        vertex(consumer, pose, x0, z1, u0, v1, light, overlay);
        vertex(consumer, pose, x1, z1, u1, v1, light, overlay);
        vertex(consumer, pose, x1, z0, u1, v0, light, overlay);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float z, float u, float v, int light, int overlay) {
        consumer.addVertex(pose, x, TOP, z).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
