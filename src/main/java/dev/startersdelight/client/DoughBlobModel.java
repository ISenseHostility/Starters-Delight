package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.startersdelight.StartersDelight;
import dev.startersdelight.entity.DoughBlob;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.FastColor;

/** A lump of dough that still wears the cloth of its jar. Only the dough is tinted by strain. */
public class DoughBlobModel extends EntityModel<DoughBlob> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(StartersDelight.id("dough_blob"), "main");

    private final ModelPart dough;
    private final ModelPart cloth;
    private int tint = -1;

    public DoughBlobModel(ModelPart root) {
        dough = root.getChild("dough");
        cloth = root.getChild("cloth");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("dough", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -7.0F, -5.0F, 10.0F, 7.0F, 10.0F)
                .texOffs(0, 17).addBox(-4.0F, -9.0F, -4.0F, 8.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        root.addOrReplaceChild("cloth", CubeListBuilder.create()
                .texOffs(32, 17).addBox(-3.5F, -1.0F, -3.5F, 7.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(0.5F, 15.0F, 0.5F, 0.0F, 0.3F, 0.08F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void setupAnim(DoughBlob blob, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        tint = blob.color();
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        dough.render(pose, buffer, light, overlay, FastColor.ARGB32.multiply(color, tint));
        cloth.render(pose, buffer, light, overlay, color);
    }
}
