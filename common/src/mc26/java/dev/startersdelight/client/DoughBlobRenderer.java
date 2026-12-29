package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.startersdelight.compat.Mc;
import dev.startersdelight.entity.DoughBlob;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public class DoughBlobRenderer extends MobRenderer<DoughBlob, DoughBlobRenderer.State, DoughBlobModel> {
    private static final Identifier WILD = Mc.id("textures/entity/dough_blob.png");
    private static final Identifier CALM = Mc.id("textures/entity/dough_blob_calm.png");

    public DoughBlobRenderer(EntityRendererProvider.Context context) {
        super(context, new DoughBlobModel(context.bakeLayer(DoughBlobLayer.LOCATION)), 0.35F);
        addLayer(new Cloth(this, context.bakeLayer(DoughBlobLayer.LOCATION).getChild("cloth")));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DoughBlob blob, State state, float partialTick) {
        super.extractRenderState(blob, state, partialTick);
        state.squish = blob.squish(partialTick);
        state.color = blob.color();
        state.calm = blob.isCalm();
    }

    @Override
    protected void scale(State state, PoseStack pose) {
        float width = 1.0F / (state.squish / 1.5F + 1.0F);
        pose.scale(width, 1.0F / width, width);
    }

    @Override
    protected int getModelTint(State state) {
        return state.color;
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return texture(state);
    }

    private static Identifier texture(State state) {
        return state.calm ? CALM : WILD;
    }

    public static class State extends LivingEntityRenderState {
        private float squish;
        private int color = -1;
        private boolean calm;
    }

    /** The cloth of the jar keeps its own color. */
    private static class Cloth extends RenderLayer<State, DoughBlobModel> {
        private final ModelPart cloth;

        private Cloth(RenderLayerParent<State, DoughBlobModel> renderer, ModelPart cloth) {
            super(renderer);
            this.cloth = cloth;
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            if (state.isInvisible) return;
            collector.submitModelPart(cloth, pose, RenderTypes.entityCutout(texture(state)), light, getOverlayCoords(state, 0.0F), null);
        }
    }
}
