package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.util.SeasoningVessel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Рубленая зелень на поверхности блюда в вoке, горшке и котле: мелкие зеленоватые крапинки по верхней грани, а не
 * объёмный предмет. Рисуется плоским квадратом с серой текстурой textures/block/herb_garnish_overlay.png (16x16, её можно
 * свободно перерисовать), окрашенной цветом листа-источника.
 */
public final class HerbGarnish {
    public static final ResourceLocation TEXTURE = KaleidoscopeCuisine.id("textures/block/herb_garnish_overlay.png");

    /** Рисует крапинки, если в сосуд добавлена зелень. y — высота поверхности в координатах блока, min..max — границы по X и Z. */
    public static void render(Object vesselObject, PoseStack poseStack, MultiBufferSource buffer, int light, float y, float min, float max) {
        if (!(vesselObject instanceof SeasoningVessel vessel) || !vessel.kcuisine$seasoning().hasHerbs()) {
            return;
        }
        int rgb = HerbColors.of(vessel.kcuisine$seasoning().herbSource());
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        PoseStack.Pose pose = poseStack.last();
        Matrix4f matrix = pose.pose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));
        quad(consumer, matrix, pose, min, y, min, 0.0F, 0.0F, r, g, b, light);
        quad(consumer, matrix, pose, min, y, max, 0.0F, 1.0F, r, g, b, light);
        quad(consumer, matrix, pose, max, y, max, 1.0F, 1.0F, r, g, b, light);
        quad(consumer, matrix, pose, max, y, min, 1.0F, 0.0F, r, g, b, light);
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, PoseStack.Pose pose, float x, float y, float z, float u,
                             float v, int r, int g, int b, int light) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(r, g, b, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private HerbGarnish() {}
}
