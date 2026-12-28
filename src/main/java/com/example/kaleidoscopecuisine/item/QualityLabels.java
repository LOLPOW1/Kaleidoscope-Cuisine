package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.init.ModComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import com.example.kaleidoscopecuisine.util.CookeryQualityHelper;

/**
 * Единая подпись уровня блюда в подсказке: только название ступени (Обычное, Хорошее, Отличное, Шедевр) цветом качества,
 * без префикса и без английских названий Kaleidoscope. У блюд с мастерством (TECHNIQUE) подпись выводит TooltipEvents,
 * поэтому здесь для них ничего не добавляется, чтобы строка не дублировалась.
 */
public final class QualityLabels {
    /** Строка качества для предмета без мастерства (например, банка старого сохранения) или null. */
    @Nullable
    public static Component of(ItemStack stack) {
        if (!CookeryQualityHelper.hasQuality(stack) || stack.has(ModComponents.TECHNIQUE.get())) {
            return null;
        }
        var quality = CookeryQualityHelper.getQuality(stack);
        // те же цвета, что у ступеней мастерства: Обычное тёмно-серое, Хорошее белое, Отличное зелёное, Шедевр золотой
        ChatFormatting color = switch (quality) {
            case POOR -> ChatFormatting.DARK_GRAY;
            case STANDARD -> ChatFormatting.WHITE;
            case EXCELLENT -> ChatFormatting.GREEN;
            case SUPERB -> ChatFormatting.GOLD;
        };
        return Component.translatable("tooltip.kaleidoscope_cuisine.quality." + quality.getSerializedName()).withStyle(color);
    }

    private QualityLabels() {}
}
