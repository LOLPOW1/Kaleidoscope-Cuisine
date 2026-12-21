package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.IngredientCategory;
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
    /** Во сколько раз быстрее греется нарезка, не помешанная минимальное число раз, после «готово» и до HALF_BURN. */
    public static final float UNSTIRRED_BOOST = 6.0F;
    /**
     * То же для ЦЕЛОГО (ненарезанного) продукта: крупный кусок не подгорает рывком, у него обычная скорость нагрева и после «готово»
     * (множитель 1.0 = без ускорения). Раньше цельные продукты получали тот же x6 и после 90 сгорали почти мгновенно.
     */
    public static final float UNSTIRRED_BOOST_WHOLE = 1.0F;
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

    /** Скорость нагрева целого продукта, который режется (тег choppable): крупные куски прогреваются медленнее прочих. */
    public static final float WHOLE_CHOPPABLE_RATE = 0.6F;

    /** Скорость нагрева ЦЕЛОГО исходного продукта (основа для времени нарезки: она всегда готовится быстрее целого). */
    public static float wholeRate(ItemStack stack) {
        return IngredientRules.isChoppable(CutFoodItem.resolve(stack)) ? WHOLE_CHOPPABLE_RATE : 1.0F;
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

    /** Самая крупная нарезка (chunks) доходит до «готово» (90) за 80% времени, за которое до него доходит целый продукт. */
    public static final float COARSEST_CUT_TIME_FRACTION = 0.8F;
    /** Каждая следующая, более мелкая форма доходит до «готово» ровно на 50 тиков (2.5 секунды) быстрее предыдущей. */
    public static final float CUT_STEP_TICKS = 50.0F;
    /** Быстрее этого времени (5 секунд) до «готово» не доходит даже фарш: при очень быстрой базовой готовке шаги равномерно сожмутся. */
    public static final float MIN_COOK_TICKS = 100.0F;
    /** Щит после «готово»: 55 тиков (2.75 секунды) ингредиент стоит ровно на 90 и не идёт к пережарке (90 -> 140). */
    public static final int BURN_SHIELD_TICKS = 55;
    /** Овощи и фрукты (и их нарезка) доходят до «готово» на 2 секунды (40 тиков) дольше. */
    public static final int PRODUCE_EXTRA_TICKS = 40;
    /** Мясо (и его нарезка) доходит до «готово» на 3.5 секунды (70 тиков) быстрее: 2 секунды плюс ещё 1.5 секунды. */
    public static final int MEAT_FASTER_TICKS = 70;
    /**
     * Справедливый темп после «готово»: путь от 90 до 140 занимает не меньше 10 секунд (200 тиков) у любого ингредиента, в том числе
     * у мелкой нарезки (раньше она проходила его за доли секунды и сгорала мгновенно). Это потолок скорости после щита.
     */
    public static final float MIN_BURN_TICKS = 200.0F;
    public static final float MAX_BURN_RATE = (BURN_AT - PERFECT_MIN) / MIN_BURN_TICKS;
    /** Потолок скорости «подгорания с одной стороны» (до полусгоревшего 122): не быстрее 4 секунд (80 тиков) на путь 90 -> 122. */
    public static final float MIN_SCORCH_TICKS = 80.0F;
    public static final float MAX_SCORCH_RATE = (HALF_BURN - PERFECT_MIN) / MIN_SCORCH_TICKS;

    /** Прибавка ко времени до «готово» для категории продукта (в тиках): овощи и фрукты +40, мясо -40, остальное 0. */
    public static int doneOffsetTicks(IngredientCategory category) {
        return switch (category) {
            case VEGETABLE, FRUIT -> PRODUCE_EXTRA_TICKS;
            case MEAT -> -MEAT_FASTER_TICKS;
            default -> 0;
        };
    }

    /** Число шагов нарезки от самой крупной формы (chunks) до самой мелкой (minced): 5 переходов между 6 формами. */
    public static final int CUT_STEPS = 5;

    /** Томление в воке: мясо подгорает на столько секунд позже, чтобы успеть долить воду. */
    public static final int SIMMER_MEAT_GRACE_SECONDS = 4;

    /** Прибавка к времени готовки в секундах: общая и за жидкость в сосуде. */
    public static int extraSeconds(boolean withLiquids) {
        return EXTRA_COOK_SECONDS + (withLiquids ? EXTRA_LIQUID_SECONDS : 0);
    }

    private CookingModel() {}
}
