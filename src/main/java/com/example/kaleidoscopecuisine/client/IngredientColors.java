package com.example.kaleidoscopecuisine.client;

import com.example.kaleidoscopecuisine.cook.LiquidEntry;
import com.example.kaleidoscopecuisine.cook.LiquidKind;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;

/**
 * Единый конвейер цвета ингредиента (нарезка, соки, жидкости в воке):
 * 1) JSON ingredient_modifiers (raw_color / cooked_color) — для ванили, Kaleidoscope и редких предметов;
 * 2) автоматически по текстуре (самый яркий насыщенный цвет, SpriteColors) — чтобы работал любой мод.
 * Готовность: сырое -> готовое (cooked) -> чёрное при пережарке. Результаты — RGB без альфы (ARGB: 0xFF000000 | rgb).
 */
public final class IngredientColors {
    private static final Map<Item, Integer> SAMPLED = new HashMap<>();
    private static final int BURNT_BLACK = 0x000000;

    /** Цвет слоя жидкости: из данных, иначе (сок) — единый конвейер по предмету-источнику. Общий для вока и горшка. */
    public static int liquidLayer(LiquidEntry entry) {
        if (entry.color() == 0 && entry.custom() != null && !entry.custom().sources().isEmpty()) {
            return blend(entry.custom().sources()); // смешанная жидкость: средний цвет её продуктов
        }
        return entry.color() != 0 || entry.kind() == LiquidKind.WATER
                ? entry.color() : raw(BuiltInRegistries.ITEM.get(entry.key()));
    }

    /** Средний цвет продуктов (RGB без альфы); пустой список даёт нейтральный серый. */
    public static int blend(java.util.List<net.minecraft.resources.ResourceLocation> sources) {
        long r = 0;
        long g = 0;
        long b = 0;
        int n = 0;
        for (net.minecraft.resources.ResourceLocation id : sources) {
            if (!BuiltInRegistries.ITEM.containsKey(id)) {
                continue;
            }
            int color = raw(BuiltInRegistries.ITEM.get(id));
            r += color >> 16 & 0xFF;
            g += color >> 8 & 0xFF;
            b += color & 0xFF;
            n++;
        }
        return n == 0 ? 0x808080 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    public static int raw(Item item) {
        var modifier = IngredientModifiers.client(item);
        if (modifier.rawColor().isPresent()) {
            return modifier.rawColor().getAsInt() & 0xFFFFFF;
        }
        return SAMPLED.computeIfAbsent(item, SpriteColors::sample);
    }

    public static int cooked(Item item) {
        var modifier = IngredientModifiers.client(item);
        if (modifier.cookedColor().isPresent()) {
            return modifier.cookedColor().getAsInt() & 0xFFFFFF;
        }
        // без описания: готовое = сырое, потемневшее и «подрумяненное»
        return mix(raw(item), 0x5A3A1C, 0.4F);
    }

    /** Цвет при готовности doneness (проценты ступенями): 0 = сырое, 100 = готово, 140+ = чёрное. */
    public static int forDoneness(Item item, int doneness) {
        if (doneness <= 0) {
            return raw(item);
        }
        if (doneness <= 100) {
            return mix(raw(item), cooked(item), doneness / 100.0F);
        }
        return mix(cooked(item), BURNT_BLACK, Mth.clamp((doneness - 100) / 40.0F, 0.0F, 1.0F));
    }

    public static void clear() {
        SAMPLED.clear();
    }

    private static int mix(int a, int b, float weight) {
        int r = Math.round(Mth.lerp(weight, (a >> 16) & 0xFF, (b >> 16) & 0xFF));
        int g = Math.round(Mth.lerp(weight, (a >> 8) & 0xFF, (b >> 8) & 0xFF));
        int bl = Math.round(Mth.lerp(weight, a & 0xFF, b & 0xFF));
        return (r << 16) | (g << 8) | bl;
    }

    private IngredientColors() {}
}
