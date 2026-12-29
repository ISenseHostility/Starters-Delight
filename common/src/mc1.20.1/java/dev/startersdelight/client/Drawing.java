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
        consumer.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(overlay).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }

    /** Texture coordinates inside of a sprite still went from 0 to 16. */
    static float u(TextureAtlasSprite sprite, float u) {
        return sprite.getU(u * 16.0F);
    }

    static float v(TextureAtlasSprite sprite, float v) {
        return sprite.getV(v * 16.0F);
    }

    /** The game does not apply the scale of an entity by itself yet. */
    static float extraScale(LivingEntity entity) {
        return entity.getScale();
    }

    static void screenBackground(Screen screen, GuiGraphics graphics) {
        screen.renderBackground(graphics);
    }
}
