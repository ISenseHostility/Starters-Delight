package dev.startersdelight.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;

/** Only the dough, because it gets tinted. The cloth is a layer on top. */
public class DoughBlobModel extends EntityModel<DoughBlobRenderer.State> {
    public DoughBlobModel(ModelPart root) {
        super(root);
        root.getChild("cloth").visible = false;
    }
}
