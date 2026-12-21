package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.modifier.IngredientModifiers;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.Quality;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Вспомогательные расчёты блюда. Само качество считает скрытое «усилие» повара ({@link Effort}); здесь остались бонус нарезки
 * для вкусовых черт и перевод ступени мастерства в качество Kaleidoscope.
 */
public final class CookScoring {
    /**
     * Бонус за нарезку: +8, если в воке намеренный микс разных форм (контраст текстур, например бруски + соломка)
     * ИЛИ все нарезанные продукты однородно мелкие (diced / minced) и нецелых нет.
     */
    public static float cutBonus(List<ItemStack> inputs) {
        java.util.Set<CutForm> forms = java.util.EnumSet.noneOf(CutForm.class);
        boolean uncut = false;
        for (ItemStack stack : inputs) {
            CutForm cut = stack.get(ModComponents.CUT_FORM.get());
            if (cut != null) {
                forms.add(cut);
            } else if (IngredientRules.isChoppable(stack)) {
                uncut = true;
            }
        }
        if (forms.size() >= 2) {
            return 8.0F;
        }
        boolean fine = forms.size() == 1 && (forms.contains(CutForm.DICED) || forms.contains(CutForm.MINCED));
        return fine && !uncut ? 8.0F : 0.0F;
    }

    /** Качество Kaleidoscope строго по ступени мастерства: одна шкала для подписи, эффектов и «Тепла». */
    public static Quality qualityOf(Technique tier) {
        return switch (tier) {
            case MASTERPIECE -> Quality.SUPERB;
            case EXCELLENT -> Quality.EXCELLENT;
            case GOOD -> Quality.STANDARD;
            case POOR -> Quality.POOR;
        };
    }

    public static Quality qualityOf(float score) {
        return qualityOf(Technique.fromScore(Math.round(score)));
    }

    private CookScoring() {}
}
