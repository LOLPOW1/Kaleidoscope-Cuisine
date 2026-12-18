package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.KaleidoscopeCuisine;
import com.example.kaleidoscopecuisine.cook.CookingModel;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Круговой индикатор готовности одного ингредиента: циферблат (cooking_dial.png) окрашивается по готовности, стрелка
 * (cooking_needle.png) идёт по часовой стрелке от 12 часов. Это режим повышенной сложности (config
 * moreDifficultCookProgressBar): никаких меток зон, готовность определяется на глаз. Серый полупрозрачный = сырое, к «Готово» плавно зеленеет,
 * при пережарке красный и пульсирует, сгоревшее чёрное и непрозрачное.
 */
public final class CookingDial {
    private static final ResourceLocation DIAL = KaleidoscopeCuisine.id("textures/gui/cooking_dial.png");
    private static final ResourceLocation NEEDLE = KaleidoscopeCuisine.id("textures/gui/cooking_needle.png");
    private static final int TEXTURE_SIZE = 32;
    /**
     * Стрелка в спрайте нарисована по диагонали вверх-вправо: по пикселям это около 30° от вертикали (а не 45°). Смещение
     * компенсирует это, чтобы в начале готовки стрелка смотрела ровно на 12 часов. Если заменить спрайт стрелки, меняется
     * только эта константа.
     */
    static final float NEEDLE_BASE_DEGREES = -30.0F;
    private static final int BURNED_COLOR = 0x1A1A1A;

    private CookingDial() {}

    /** Рисует циферблат и стрелку размером size в точке (x, y); progress — готовность в процентах шкалы CookingModel. */
    public static void draw(GuiGraphics g, int x, int y, int size, float progress, boolean burnt, float time) {
        float[] color = tint(progress, burnt, time);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
        g.blit(DIAL, x, y, size, size, 0.0F, 0.0F, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        g.pose().pushPose();
        g.pose().translate(x + size / 2.0F, y + size / 2.0F, 0.0F);
        g.pose().mulPose(Axis.ZP.rotationDegrees(needleAngle(progress, burnt)));
        g.blit(NEEDLE, -size / 2, -size / 2, size, size, 0.0F, 0.0F, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
        g.pose().popPose();
    }

    /** Угол стрелки: полный оборот от «сырого» до «сгорело». */
    static float needleAngle(float progress, boolean burnt) {
        float fraction = burnt ? 1.0F : Mth.clamp(progress / CookingModel.BURN_AT, 0.0F, 1.0F);
        return NEEDLE_BASE_DEGREES + fraction * 360.0F;
    }

    /** Цвет циферблата (r, g, b, a) для готовности. */
    static float[] tint(float progress, boolean burnt, float time) {
        if (burnt || progress >= CookingModel.BURN_AT) {
            return new float[]{(BURNED_COLOR >> 16 & 0xFF) / 255.0F, (BURNED_COLOR >> 8 & 0xFF) / 255.0F, (BURNED_COLOR & 0xFF) / 255.0F, 1.0F};
        }
        if (progress > CookingModel.PERFECT_MAX) {
            float pulse = 0.75F + 0.25F * Mth.sin(time * 0.6F);
            return new float[]{0.95F, 0.12F, 0.1F, pulse};
        }
        float t = Mth.clamp(progress / CookingModel.PERFECT_MIN, 0.0F, 1.0F);
        return new float[]{
                Mth.lerp(t, 0.65F, 0.2F),
                Mth.lerp(t, 0.65F, 0.95F),
                Mth.lerp(t, 0.65F, 0.25F),
                Mth.lerp(t, 0.5F, 1.0F)};
    }
}
