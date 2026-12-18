package com.example.kaleidoscopecuisine.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Автоматический цвет продукта для неизвестных предметов (в том числе из модов).
 * Берётся НЕ среднее арифметическое, а самый яркий насыщенный цвет из центра спрайта:
 * прозрачные пиксели и тёмные контуры пропускаются, пиксели делятся на 12 тоновых секторов, побеждает сектор
 * с наибольшей суммой насыщенность*яркость, его пиксели усредняются. Если насыщенных пикселей нет (серый предмет) —
 * берётся среднее центральных светлых. Пиксели читаются рефлексией; при неудаче цвет строится из id предмета.
 */
public final class SpriteColors {
    private static Method pixelMethod;
    private static boolean pixelMethodSearched;

    /** RGB без альфы (ARGB собирается там, где используется: 0xFF000000 | rgb). */
    public static int sample(Item item) {
        try {
            Minecraft mc = Minecraft.getInstance();
            BakedModel model = mc.getItemRenderer().getItemModelShaper().getItemModel(item);
            TextureAtlasSprite sprite = model.getParticleIcon();
            SpriteContents contents = sprite.contents();
            Object image = findImage(contents);
            if (image != null) {
                int color = analyze(image, contents.width(), contents.height());
                if (color >= 0) {
                    return color;
                }
            }
        } catch (Throwable ignored) {
            // падать нельзя: используем запасной цвет
        }
        return fallback(item);
    }

    private static Object findImage(Object contents) throws ReflectiveOperationException {
        for (Field field : contents.getClass().getDeclaredFields()) {
            Class<?> type = field.getType();
            boolean single = type.getName().equals("com.mojang.blaze3d.platform.NativeImage");
            boolean array = type.isArray() && type.getComponentType().getName().equals("com.mojang.blaze3d.platform.NativeImage");
            if (!single && !array) {
                continue;
            }
            field.setAccessible(true);
            Object value = field.get(contents);
            if (value == null) {
                continue;
            }
            if (array) {
                return Array.getLength(value) > 0 ? Array.get(value, 0) : null;
            }
            return value;
        }
        return null;
    }

    private static Method pixelMethod(Class<?> imageClass) {
        if (!pixelMethodSearched) {
            pixelMethodSearched = true;
            for (String name : new String[]{"getPixelRGBA", "getPixel"}) {
                try {
                    pixelMethod = imageClass.getMethod(name, int.class, int.class);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // пробуем следующее имя
                }
            }
        }
        return pixelMethod;
    }

    /** Возвращает RGB или -1, если пикселей не нашлось. */
    private static int analyze(Object image, int width, int height) throws ReflectiveOperationException {
        Method method = pixelMethod(image.getClass());
        if (method == null) {
            return -1;
        }
        int x0 = Math.max(0, Math.round(width * 0.2F));
        int x1 = Math.min(width, Math.round(width * 0.8F));
        int y0 = Math.max(0, Math.round(height * 0.2F));
        int y1 = Math.min(height, Math.round(height * 0.8F));

        List<float[]> pixels = new ArrayList<>(); // {r, g, b, hue, saturation, value}
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int p = (Integer) method.invoke(image, x, y);
                int a = (p >>> 24) & 0xFF;
                if (a < 200) {
                    continue; // прозрачный / полупрозрачный край
                }
                int r = p & 0xFF;
                int g = (p >>> 8) & 0xFF;
                int b = (p >>> 16) & 0xFF; // NativeImage хранит ABGR
                int lum = (r * 299 + g * 587 + b * 114) / 1000;
                if (lum < 50) {
                    continue; // тёмный контур
                }
                pixels.add(hsv(r, g, b));
            }
        }
        if (pixels.isEmpty()) {
            return -1;
        }

        // 12 тоновых секторов; считаем вес = насыщенность * яркость только у насыщенных пикселей
        float[] weight = new float[12];
        boolean vivid = false;
        for (float[] px : pixels) {
            if (px[4] >= 0.25F) {
                weight[Math.min(11, (int) (px[3] / 30.0F))] += px[4] * px[5];
                vivid = true;
            }
        }
        long r = 0, g = 0, b = 0;
        int count = 0;
        if (vivid) {
            int best = 0;
            for (int i = 1; i < 12; i++) {
                if (weight[i] > weight[best]) best = i;
            }
            for (float[] px : pixels) {
                if (px[4] >= 0.25F && Math.min(11, (int) (px[3] / 30.0F)) == best) {
                    r += (long) px[0]; g += (long) px[1]; b += (long) px[2]; count++;
                }
            }
        } else {
            for (float[] px : pixels) {
                r += (long) px[0]; g += (long) px[1]; b += (long) px[2]; count++;
            }
        }
        if (count == 0) {
            return -1;
        }
        return boost((int) (r / count), (int) (g / count), (int) (b / count));
    }

    private static float[] hsv(int r, int g, int b) {
        float max = Math.max(r, Math.max(g, b)) / 255.0F;
        float min = Math.min(r, Math.min(g, b)) / 255.0F;
        float delta = max - min;
        float hue = 0.0F;
        if (delta > 0.0F) {
            float rf = r / 255.0F, gf = g / 255.0F, bf = b / 255.0F;
            if (max == rf) hue = 60.0F * (((gf - bf) / delta) % 6.0F);
            else if (max == gf) hue = 60.0F * (((bf - rf) / delta) + 2.0F);
            else hue = 60.0F * (((rf - gf) / delta) + 4.0F);
            if (hue < 0.0F) hue += 360.0F;
        }
        float saturation = max == 0.0F ? 0.0F : delta / max;
        return new float[]{r, g, b, hue, saturation, max};
    }

    /** Не даём цвету получиться слишком тёмным: серый шаблон умножается на цвет. */
    private static int boost(int r, int g, int b) {
        float max = Math.max(r, Math.max(g, b)) / 255.0F;
        float factor = max < 0.6F && max > 0.0F ? 0.6F / max : 1.0F;
        return (Mth.clamp(Math.round(r * factor), 0, 255) << 16)
                | (Mth.clamp(Math.round(g * factor), 0, 255) << 8)
                | Mth.clamp(Math.round(b * factor), 0, 255);
    }

    private static int fallback(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        float hue = Math.floorMod(id.hashCode(), 360) / 360.0F;
        return Mth.hsvToRgb(hue, 0.5F, 0.85F) & 0xFFFFFF;
    }

    private SpriteColors() {}
}
