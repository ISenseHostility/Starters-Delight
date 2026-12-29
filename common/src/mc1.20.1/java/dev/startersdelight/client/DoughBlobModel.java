package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.startersdelight.entity.DoughBlob;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/** Only the dough is tinted by strain, the cloth is not. */
public class DoughBlobModel extends EntityModel<DoughBlob> {
    private final ModelPart dough;
    private final ModelPart cloth;
    private int tint = -1;

    public DoughBlobModel(ModelPart root) {
        dough = root.getChild("dough");
        cloth = root.getChild("cloth");
    }

    @Override
    public void setupAnim(DoughBlob blob, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        tint = blob.color();
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        dough.render(pose, buffer, light, overlay, red * (tint >> 16 & 0xFF) / 255.0F, green * (tint >> 8 & 0xFF) / 255.0F, blue * (tint & 0xFF) / 255.0F, alpha);
        cloth.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }
}
