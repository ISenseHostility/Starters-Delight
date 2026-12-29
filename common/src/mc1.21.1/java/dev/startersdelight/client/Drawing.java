package dev.startersdelight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.LivingEntity;

/** The parts of drawing that changed between Minecraft 1.20.1 and 1.21.1. */
final class Drawing {
    private Drawing() {}

    static void vertexFacingUp(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, int overlay) {
        consumer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
    }

    static float u(TextureAtlasSprite sprite, float u) {
        return sprite.getU(u);
    }

    static float v(TextureAtlasSprite sprite, float v) {
        return sprite.getV(v);
    }

    /** The game applies the scale of an entity by itself. */
    static float extraScale(LivingEntity entity) {
        return 1.0F;
    }

    /** Screens draw their own background since Minecraft 1.20.2. */
    static void screenBackground(Screen screen, GuiGraphics graphics) {}
}
