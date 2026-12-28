package com.example.kaleidoscopecuisine.util;

import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.Quality;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class CookeryQualityHelper {
    private static final ResourceLocation QUALITY_ID =
            ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "quality");

    @SuppressWarnings("unchecked")
    @Nullable
    private static DataComponentType<Quality> type() {
        return (DataComponentType<Quality>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(QUALITY_ID);
    }

    public static boolean hasQuality(ItemStack stack) {
        DataComponentType<Quality> t = type();
        return t != null && stack.has(t);
    }

    public static Quality getQuality(ItemStack stack) {
        DataComponentType<Quality> t = type();
        if (t == null) {
            return Quality.STANDARD;
        }
        Quality q = stack.get(t);
        return q != null ? q : Quality.STANDARD;
    }

    public static void setQuality(ItemStack stack, Quality quality) {
        DataComponentType<Quality> t = type();
        if (t != null) {
            stack.set(t, quality);
        }
    }

    public static FoodProperties modifyFoodProperties(FoodProperties raw, Quality quality) {
        if (quality == Quality.POOR) {
            return new FoodProperties(
                    Math.max(1, Math.round(raw.nutrition() * 0.5F)),
                    raw.saturation() * 0.5F,
                    raw.canAlwaysEat(),
                    raw.eatSeconds(),
                    raw.usingConvertsTo(),
                    raw.effects()
            );
        }
        return raw;
    }
}
