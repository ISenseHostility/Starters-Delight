package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.entity.DoughBlob;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DoughBlobRenderer extends MobRenderer<DoughBlob, DoughBlobModel> {
    private static final ResourceLocation WILD = StartersDelight.id("textures/entity/dough_blob.png");
    private static final ResourceLocation CALM = StartersDelight.id("textures/entity/dough_blob_calm.png");

    public DoughBlobRenderer(EntityRendererProvider.Context context) {
        super(context, new DoughBlobModel(context.bakeLayer(DoughBlobModel.LAYER)), 0.35F);
    }

    @Override
    protected void scale(DoughBlob blob, PoseStack pose, float partialTick) {
        float width = 1.0F / (blob.squish(partialTick) / 1.5F + 1.0F);
        pose.scale(width, 1.0F / width, width);
    }

    @Override
    public ResourceLocation getTextureLocation(DoughBlob blob) {
        return blob.isCalm() ? CALM : WILD;
    }
}
