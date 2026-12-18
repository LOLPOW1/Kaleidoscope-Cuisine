package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.item.CutFoodItem;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Модель готовки в воке. Готовность измеряется в процентах от «идеально»:
 * <pre>
 *   0-30   сырое
 *  30-90   недожарено
 *  90-110  идеально
 * 110-140  пережарено
 *   140+   сгорело
 * </pre>
 * Скорость роста готовности = база * нарезка * жидкость * перегрев (если давно не переворачивали).
 */
public final class CookingModel {
    public static final float PERFECT_MIN = 90.0F;
    public static final float PERFECT_MAX = 110.0F;
    public static final float BURN_AT = 140.0F;
    /** До какой готовности быстро подгорает несваренная с обеих сторон еда (полусгоревшая: красная, но ещё не чёрная). */
    public static final float HALF_BURN = 122.0F;
    /** Во сколько раз быстрее греется еда, не помешанная минимальное число раз, после «готово» и до HALF_BURN. */
    public static final float UNSTIRRED_BOOST = 6.0F;
    public static final float RAW_BELOW = 30.0F;
    /** С такого числа слоёв жира в воке готовка переходит во фритюр. */
    public static final int DEEP_FRY_LAYERS = 4;
    /**
     * С этой готовности продукт считается приготовленным: сырые риски еды (вероятностные эффекты вроде голода от курицы
     * или отравления картофелем) исчезают, мясо и рыба перестают считаться сырыми. Единый порог для оценки и эффектов.
     */
    public static final float COOKED_FROM = 60.0F;

    /** Минимальный интервал между засчитываемыми переворотами лопаткой (тики). */
    public static final int MIN_FLIP_INTERVAL = 8;
    /** Раньше этой готовности блюдо снять нельзя. */
    public static final float MIN_SERVABLE = 15.0F;
    /** Те же интервалы, что в PotBlockEntity: сгоревшее дымится 20 с, готовое ждёт 40 с. */
    public static final int BURNT_TICKS = 20 * 20;
    public static final int TAKEOUT_TICKS = 40 * 20;
    /** Служебный таймер: пока он > 0, вок Kaleidoscope обновляет клиентов каждые 5 тиков. */
    public static final int KEEP_ALIVE_TICKS = 60 * 20;

    public static final int STAGE_EMPTY = 0;
    public static final int STAGE_RAW = 1;
    public static final int STAGE_UNDER = 2;
    public static final int STAGE_PERFECT = 3;
    public static final int STAGE_OVER = 4;
    public static final int STAGE_BURNT = 5;

    public static int stage(float progress) {
        if (progress < RAW_BELOW) return STAGE_RAW;
        if (progress < PERFECT_MIN) return STAGE_UNDER;
        if (progress <= PERFECT_MAX) return STAGE_PERFECT;
        if (progress < BURN_AT) return STAGE_OVER;
        return STAGE_BURNT;
    }

    /** Ключ для перевода: hud.kaleidoscope_cuisine.wok.stage.<key>. */
    public static String stageKey(int stage) {
        return switch (stage) {
            case STAGE_RAW -> "raw";
            case STAGE_UNDER -> "under";
            case STAGE_PERFECT -> "perfect";
            case STAGE_OVER -> "over";
            case STAGE_BURNT -> "burnt";
            default -> "empty";
        };
    }

    /** Скорость нагрева ингредиента: мельче нарезка — быстрее готовится (и подгорает), крупнее — медленнее. */
    /** Нарезка всегда греется быстрее целого продукта (мелкие кусочки прогреваются быстрее), и тем быстрее, чем мельче форма. */
    public static float cutRate(@Nullable CutForm cut) {
        if (cut == null) return 0.6F;
        return switch (cut) {
            case CHUNKS -> 1.1F;
            case STRIPS -> 1.2F;
            case SLICES -> 1.3F;
            case JULIENNE -> 1.45F;
            case DICED -> 1.6F;
            case MINCED -> 1.8F;
        };
    }

    /** Средняя скорость нагрева по формам нарезки, взвешенная сытностью продукта (крупные продукты влияют сильнее). */
    public static float weightedCutRate(List<ItemStack> inputs) {
        float sum = 0.0F;
        float weights = 0.0F;
        for (ItemStack stack : inputs) {
            if (stack.isEmpty()) {
                continue;
            }
            FoodProperties food = CutFoodItem.resolve(stack).getItem().getDefaultInstance().get(DataComponents.FOOD);
            float weight = Math.max(1.0F, food == null ? 1.0F : food.nutrition());
            CutForm cut = stack.get(ModComponents.CUT_FORM.get());
            sum += weight * ((cut != null || IngredientRules.isChoppable(stack)) ? cutRate(cut) : 1.0F);
            weights += weight;
        }
        return weights == 0.0F ? 1.0F : sum / weights;
    }

    /** Насколько форма подходит для жарки (0..100). */
    public static float cutFit(@Nullable CutForm cut) {
        if (cut == null) return 40.0F;
        return switch (cut) {
            case CHUNKS -> 60.0F;
            case STRIPS -> 80.0F;
            case SLICES -> 100.0F;
            case JULIENNE -> 95.0F;
            case DICED -> 75.0F;
            case MINCED -> 50.0F;
        };
    }

    /** Оценка попадания в идеальную прожарку (0..100). */
    public static float doneness(float progress) {
        if (progress <= 40.0F) return 0.0F;
        if (progress < PERFECT_MIN) return (progress - 40.0F) / (PERFECT_MIN - 40.0F) * 100.0F;
        if (progress <= PERFECT_MAX) return 100.0F;
        if (progress < BURN_AT) return (BURN_AT - progress) / (BURN_AT - PERFECT_MAX) * 100.0F;
        return 0.0F;
    }

    /** Штраф за неравномерность: чем дольше еда лежала без переворота, тем она «пятнистее». */
    public static float evenness(int scorchTicks) {
        return 100.0F - Mth.clamp(scorchTicks / 10.0F, 0.0F, 60.0F);
    }

    /** Каждому ингредиенту без исключений добавлено 4 секунды готовки, а при готовке с жидкостями ещё 2 секунды. */
    public static final int EXTRA_COOK_SECONDS = 4;
    public static final int EXTRA_LIQUID_SECONDS = 2;

    /**
     * Прибавка ко времени готовки на станциях (вок и горшок): ровно 8 секунд (160 тиков), добавляется после множителя
     * рецепта, поэтому блюдо готовится на 8 секунд дольше при любом рецепте. Котёл, Порт-Гриль и «Бриз» её не получают.
     */
    public static final int STATION_EXTRA_TICKS = 160;

    /** Готовность слота (половина пути от сырого до «готово»), с которой ингредиент уже нельзя достать из вока, горшка и котла. */
    public static final float HALF_COOKED = PERFECT_MIN / 2.0F;

    /** Мясо на этом множителе скорости проходит зону пережарки (нарезка греется быстро, ей даётся запас до подгорания). */
    public static final float CUT_OVERCOOK_RATE = 0.8F;

    /** Томление в воке: мясо подгорает на столько секунд позже, чтобы успеть долить воду. */
    public static final int SIMMER_MEAT_GRACE_SECONDS = 4;

    /** Прибавка к времени готовки в секундах: общая и за жидкость в сосуде. */
    public static int extraSeconds(boolean withLiquids) {
        return EXTRA_COOK_SECONDS + (withLiquids ? EXTRA_LIQUID_SECONDS : 0);
    }

    private CookingModel() {}
}
