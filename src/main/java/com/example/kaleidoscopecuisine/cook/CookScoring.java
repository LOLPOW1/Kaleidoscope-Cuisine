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
 * Оценка мастерства (0..100):
 * <pre>
 * 45%  попадание в идеальную прожарку (CookingModel.doneness)
 * 20%  равномерность (как часто переворачивали лопаткой)
 * 25%  подходящая нарезка ингредиентов
 * +10  если готовили на масле, -20 если без масла (без масла выше «отлично» не подняться)
 * </pre>
 */
public final class CookScoring {
    public static float technique(List<ItemStack> inputs, float progress, int scorchTicks, boolean oil) {
        float done = CookingModel.doneness(progress);
        float even = CookingModel.evenness(scorchTicks);

        float cut = cutScore(inputs);

        float score = done * 0.45F + even * 0.20F + cut * 0.25F + cutBonus(inputs) + (oil ? 10.0F : -20.0F);
        return Mth.clamp(score, 0.0F, 100.0F);
    }

    /**
     * Мастерство варки (0..100): 60% попадание в идеальную готовность, 25% подходящая нарезка,
     * +5 если вода не выкипала досуха (-15 если выкипала), плюс бонус за нарезку и за насыщенность (richness — налитые
     * жидкости, 0..10). Помешивание в варке не нужно.
     */
    public static float boiled(List<ItemStack> inputs, float progress, boolean boiledDry, float richness) {
        float score = CookingModel.doneness(progress) * 0.60F + cutScore(inputs) * 0.25F
                + cutBonus(inputs) + richness + (boiledDry ? -15.0F : 5.0F);
        return Mth.clamp(score, 0.0F, 100.0F);
    }

    private static float cutScore(List<ItemStack> inputs) {
        float cutSum = 0.0F;
        int counted = 0;
        for (ItemStack stack : inputs) {
            CutForm cut = stack.get(ModComponents.CUT_FORM.get());
            if (cut != null || IngredientRules.isChoppable(stack)) {
                counted++;
                cutSum += CookingModel.cutFit(cut);
            }
        }
        return counted == 0 ? 75.0F : cutSum / counted;
    }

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

    /** Потолок оценки «Обычного» (Technique.POOR): всё, что ниже порога «Хорошего». */
    private static final float COMMON_CAP = 34.0F;
    /** Потолок оценки при любом сгоревшем ингредиенте: выше «Хорошего» не подняться. */
    private static final float BURNED_CAP = 59.0F;
    private static final float BURNED_PENALTY = 35.0F;
    private static final float OVERCOOKED_PENALTY = 12.0F;

    /**
     * Строгая корректировка оценки по порче и усилию повара.
     * <ul>
     * <li>Штраф: -35 за каждый сгоревший (&gt;= 140) и -12 за каждый пережаренный ингредиент. Два и больше испорченных
     * (сгоревшие и пережаренные вместе) прижимают оценку к «Обычному», любой сгоревший не даёт подняться выше «Хорошего».</li>
     * <li>Базовое «Обычное»: простая домашняя готовка без усилий (только вода или без особой жидкости, без специй и
     * соусов, без редких ингредиентов, без каления вока и украшения) никогда не оценивается выше «Обычного», даже при
     * идеальной прожарке.</li>
     * </ul>
     * burned — сгоревшие слоты, overcookedAll — все пережаренные слоты (сгоревшие входят в них).
     */
    public static float rebalance(float score, int burned, int overcookedAll, boolean effort) {
        int overOnly = Math.max(0, overcookedAll - burned);
        float result = score - burned * BURNED_PENALTY - overOnly * OVERCOOKED_PENALTY;
        if (burned + overOnly >= 2) {
            result = Math.min(result, COMMON_CAP);
        } else if (burned >= 1) {
            result = Math.min(result, BURNED_CAP);
        }
        if (!effort) {
            result = Math.min(result, COMMON_CAP);
        }
        return Mth.clamp(result, 0.0F, 100.0F);
    }

    /**
     * Было ли у блюда настоящее кулинарное усилие: приправы или соусы, особая жидкость (бульон, сок, напиток, жир),
     * редкий ингредиент (бонус мастерства или свои эффекты в ingredient_modifiers) или иной приём (каление вока, украшение).
     */
    public static boolean hasEffort(List<ItemStack> filled, List<LiquidEntry> liquids, boolean seasoned, boolean specialTechnique) {
        if (seasoned || specialTechnique) {
            return true;
        }
        for (LiquidEntry liquid : liquids) {
            if (!AdditiveBudget.isPlain(liquid)) {
                return true;
            }
        }
        for (ItemStack stack : filled) {
            IngredientModifiers.Resolved modifier = IngredientModifiers.server(stack.getItem());
            if (modifier.mastery() > 0.0F || !modifier.effects().isEmpty()) {
                return true;
            }
        }
        return false;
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
