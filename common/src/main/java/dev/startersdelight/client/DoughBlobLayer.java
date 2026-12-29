package dev.startersdelight.client;

import dev.startersdelight.compat.Mc;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** The shape of the Dough Blob: a lump of dough that still wears the cloth of its jar. */
public final class DoughBlobLayer {
    public static final ModelLayerLocation LOCATION = new ModelLayerLocation(Mc.id("dough_blob"), "main");

    private DoughBlobLayer() {}

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("dough", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -7.0F, -5.0F, 10.0F, 7.0F, 10.0F)
                .texOffs(0, 17).addBox(-4.0F, -9.0F, -4.0F, 8.0F, 2.0F, 8.0F), PartPose.offset(0.0F, 24.0F, 0.0F));
        root.addOrReplaceChild("cloth", CubeListBuilder.create()
                .texOffs(32, 17).addBox(-3.5F, -1.0F, -3.5F, 7.0F, 1.0F, 7.0F), PartPose.offsetAndRotation(0.5F, 15.0F, 0.5F, 0.0F, 0.3F, 0.08F));
        return LayerDefinition.create(mesh, 64, 32);
    }
}
