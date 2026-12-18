package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.cook.CookingModel;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Простой радиальный индикатор готовности одного слота (режим по умолчанию): круговой сектор из треугольников, без значков
 * и меток.
 * <ol>
 * <li>Сырое, недоготовленное, готовое (0..100%): полупрозрачный серый сектор по часовой стрелке от 12 часов, полукруг =
 * наполовину готово, полный круг = готово.</li>
 * <li>Пережарка: заполненный серый круг плавно краснеет.</li>
 * <li>Подгорание: красный круг плавно темнеет до чёрного, сгоревшее чёрное.</li>
 * </ol>
 * Границы берутся из CookingModel: круг замыкается на PERFECT_MIN, краснеть начинает за PERFECT_MAX, чёрным становится на BURN_AT.
 */
public final class RadialProgress {
    private static final int SEGMENTS = 48;
    private static final float[] GRAY = {0.62F, 0.62F, 0.62F, 0.62F};
    private static final float[] RED = {0.90F, 0.12F, 0.10F, 0.80F};
    private static final float[] BLACK = {0.05F, 0.05F, 0.05F, 0.92F};
    /** Прогресс, на котором красный достигается полностью (серый -> красный между PERFECT_MAX и этой точкой). */
    private static final float FULL_RED = (CookingModel.PERFECT_MAX + CookingModel.BURN_AT) / 2.0F;

    private RadialProgress() {}

    /** Рисует индикатор в квадрате size x size с левым верхним углом (x, y); progress в процентах шкалы CookingModel. */
    public static void draw(GuiGraphics g, int x, int y, int size, float progress, boolean burnt) {
        float fraction = burnt ? 1.0F : Mth.clamp(progress / CookingModel.PERFECT_MIN, 0.0F, 1.0F);
        if (fraction <= 0.0F) {
            return;
        }
        float[] color = colorFor(progress, burnt);
        float radius = size / 2.0F - 0.5F;
        fan(g.pose().last().pose(), x + size / 2.0F, y + size / 2.0F, radius, fraction, color);
    }

    /**
     * Индикатор соуса: сектор растёт только от верных помешиваний (stirFraction, готовый соус = полный круг). Цвет всегда
     * читается однозначно: серый, пока идёт окно помешивания (можно мешать), голубой во время паузы эмульгирования (мешать
     * нельзя, она заканчивается сама), и снова серый, как только пауза прошла. Ошибка показывается только краткой красной
     * вспышкой (flash 1 -> 0 за секунду), а не постоянным цветом. Только у готового соуса (идёт время на сбор) круг краснеет
     * и чернеет вместе со временем (spoil), предупреждая, что соус сейчас сгорит.
     */
    public static void drawSauce(GuiGraphics g, int x, int y, int size, float stirFraction, float spoil, boolean ready, boolean resting,
                                 float flash) {
        float[] base = resting ? new float[] {0.45F, 0.80F, 1.0F, 1.0F} : GRAY;
        if (ready) {
            float k = Mth.clamp(spoil, 0.0F, 1.0F);
            base = k < 0.5F ? mix(GRAY, RED, k * 2.0F) : mix(RED, BLACK, (k - 0.5F) * 2.0F);
        }
        float[] color = flash > 0.0F ? mix(base, RED, Mth.clamp(flash, 0.0F, 1.0F)) : base;
        float radius = size / 2.0F - 0.5F;
        float cx = x + size / 2.0F;
        float cy = y + size / 2.0F;
        float[] track = {color[0], color[1], color[2], resting ? 0.55F : 0.30F};
        fan(g.pose().last().pose(), cx, cy, radius, 1.0F, track);
        float fraction = ready ? 1.0F : Mth.clamp(stirFraction, 0.0F, 1.0F);
        if (fraction > 0.0F) {
            fan(g.pose().last().pose(), cx, cy, radius, fraction, color);
        }
    }

    /** Серый до готовности и в окне «готово», затем плавно красный, затем плавно чёрный. */
    static float[] colorFor(float progress, boolean burnt) {
        if (burnt || progress >= CookingModel.BURN_AT) {
            return BLACK;
        }
        if (progress <= CookingModel.PERFECT_MAX) {
            return GRAY;
        }
        if (progress < FULL_RED) {
            return mix(GRAY, RED, (progress - CookingModel.PERFECT_MAX) / (FULL_RED - CookingModel.PERFECT_MAX));
        }
        return mix(RED, BLACK, (progress - FULL_RED) / (CookingModel.BURN_AT - FULL_RED));
    }

    private static float[] mix(float[] a, float[] b, float t) {
        float k = Mth.clamp(t, 0.0F, 1.0F);
        return new float[]{Mth.lerp(k, a[0], b[0]), Mth.lerp(k, a[1], b[1]), Mth.lerp(k, a[2], b[2]), Mth.lerp(k, a[3], b[3])};
    }

    /** Веер треугольников от центра: сектор долей fraction полного круга по часовой стрелке от 12 часов. */
    private static void fan(Matrix4f pose, float cx, float cy, float radius, float fraction, float[] c) {
        // Причина невидимости раньше: вершины шли по часовой стрелке на экране (ось y вниз), и при включённом отсечении граней
        // игра отбрасывала такие треугольники как обратные. Теперь отсечение выключено и обход против часовой стрелки.
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(pose, cx, cy, 0.0F).setColor(c[0], c[1], c[2], c[3]);
        int steps = Math.max(1, Math.round(SEGMENTS * fraction));
        for (int i = steps; i >= 0; i--) {
            double angle = -Math.PI / 2.0D + 2.0D * Math.PI * fraction * i / steps;
            buffer.addVertex(pose, cx + (float) Math.cos(angle) * radius, cy + (float) Math.sin(angle) * radius, 0.0F)
                    .setColor(c[0], c[1], c[2], c[3]);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
