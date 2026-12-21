package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.data.IngredientCategory;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.util.IngredientRules;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Готовность каждого ингредиента отдельно (вок, горшок): сырое -> готовое -> пережаренное -> сгоревшее по шкале
 * {@link CookingModel}. Скорость продукта зависит от формы нарезки (мельче нарезка, быстрее готовится и сгорает) и от типа
 * продукта (мясо готовится дольше овощей). Здесь только расчёт: индексы совпадают со слотами ингредиентов блока.
 * Из готовности слотов считается доля испорченного (спойлаж) и штраф к питательности блюда.
 */
public final class SlotCooking {
    public static final int MAX_SLOTS = 9;
    /** Выше этого значения готовность не растёт: сгоревшее дальше не горит. */
    private static final float PROGRESS_CAP = CookingModel.BURN_AT + 20.0F;
    /** Базовая доля порчи сгоревшего слота: 10% без масла и жира, 5% с ними. */
    private static final float BASE_RISK_DRY = 10.0F;
    private static final float BASE_RISK_FAT = 5.0F;

    /** Защитный период после томления (5 секунд): слот, дошедший под крышкой до «готово», не растёт, пока он не кончится. */
    public static final int SIMMER_GRACE_TICKS = 5 * 20;

    private final float[] progress = new float[MAX_SLOTS];
    /** Сколько тиков защиты осталось у слота (идёт и под крышкой, и после её снятия). */
    private final int[] graceLeft = new int[MAX_SLOTS];
    /** Слот уже получал защиту после томления: вок больше не «сжигает» его мгновенно правилом сухой жарки. */
    private final boolean[] simmered = new boolean[MAX_SLOTS];

    public float get(int slot) {
        return slot >= 0 && slot < MAX_SLOTS ? this.progress[slot] : 0.0F;
    }

    public void set(int slot, float value) {
        if (slot >= 0 && slot < MAX_SLOTS) {
            this.progress[slot] = Math.min(PROGRESS_CAP, Math.max(0.0F, value));
            this.graceLeft[slot] = 0; // новое значение (например, новый ингредиент) обнуляет защиту слота
            this.simmered[slot] = false;
        }
    }

    public void clear() {
        Arrays.fill(this.progress, 0.0F);
        Arrays.fill(this.graceLeft, 0);
        Arrays.fill(this.simmered, false);
    }

    public void fill(float value) {
        Arrays.fill(this.progress, Math.min(PROGRESS_CAP, Math.max(0.0F, value)));
        Arrays.fill(this.graceLeft, 0);
        Arrays.fill(this.simmered, false);
    }

    /** Есть ли занятый слот, который уже прошёл томление (получал защиту): сухая жарка к такому не применяется. */
    public boolean anySimmered(List<ItemStack> inputs) {
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (!inputs.get(i).isEmpty() && this.simmered[i]) {
                return true;
            }
        }
        return false;
    }

    /** Метка «слот томился» в сохранённом состоянии защиты (к остатку тиков щита прибавляется это число). */
    private static final int SIMMERED_FLAG = 100_000;

    /**
     * Состояние защиты для сохранения: остаток тиков щита по слотам (после «готово» или томления); слот, который томился,
     * помечен прибавкой SIMMERED_FLAG, поэтому обычный щит не делает слот «томлёным» после перезагрузки.
     */
    public int[] graceState() {
        int[] out = new int[MAX_SLOTS];
        for (int i = 0; i < MAX_SLOTS; i++) {
            out[i] = Math.max(0, this.graceLeft[i]) + (this.simmered[i] ? SIMMERED_FLAG : 0);
        }
        return out;
    }

    public void loadGraceState(int[] state) {
        for (int i = 0; i < MAX_SLOTS; i++) {
            int value = i < state.length ? state[i] : 0;
            if (value < 0) { // старый формат: -1 = слот томился, защита кончилась
                this.graceLeft[i] = 0;
                this.simmered[i] = true;
            } else {
                this.graceLeft[i] = value % SIMMERED_FLAG;
                this.simmered[i] = value >= SIMMERED_FLAG;
            }
        }
    }

    /** Есть ли слот, приготовленный не меньше чем наполовину (до «готово»): такие ингредиенты достать нельзя. */
    /** Все занятые слоты дошли ровно до идеальной готовности: нет сырых (ниже «готово») и нет пережаренных (выше идеала). */
    public boolean allIdeal(List<ItemStack> inputs) {
        boolean any = false;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (inputs.get(i).isEmpty()) {
                continue;
            }
            any = true;
            if (this.progress[i] < CookingModel.PERFECT_MIN || this.progress[i] > CookingModel.PERFECT_MAX) {
                return false;
            }
        }
        return any;
    }

    public boolean halfCooked(List<ItemStack> inputs) {
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (!inputs.get(i).isEmpty() && this.progress[i] >= CookingModel.HALF_COOKED) {
                return true;
            }
        }
        return false;
    }

    /** Нагрев за тик: каждый непустой слот растёт со своей скоростью, perTick — процентов за тик при скорости 1. */
    public void advance(List<ItemStack> inputs, float perTick) {
        this.advance(inputs, perTick, 0);
    }

    /**
     * То же, но мясо в зоне пережарки (от «идеально» до «сгорело») греется медленнее, так что до подгорания проходит на
     * meatBurnGraceTicks тиков больше: томление в воке даёт время долить воду, пока говядина не сгорела.
     */
    public void advance(List<ItemStack> inputs, float perTick, int meatBurnGraceTicks) {
        this.advance(inputs, perTick, meatBurnGraceTicks, false);
    }

    /**
     * То же, плюс защита после томления: когда слот под крышкой (simmering) доходит до «готово» (90), он получает 5 секунд
     * (SIMMER_GRACE_TICKS), в течение которых остаётся готовым и не греется, как под крышкой, так и сразу после её снятия.
     * Только по истечении этих секунд слот начинает постепенно идти к пережарке и подгоранию.
     */
    public void advance(List<ItemStack> inputs, float perTick, int meatBurnGraceTicks, boolean simmering) {
        this.advance(inputs, perTick, meatBurnGraceTicks, simmering, false);
    }

    /**
     * То же, плюс правило «с обеих сторон»: если еду не помешали минимальное число раз (unstirred), после «готово» (90) она
     * очень быстро (CookingModel.UNSTIRRED_BOOST) подгорает на невзболтанной стороне: прогресс бежит к полусгоревшему
     * состоянию CookingModel.HALF_BURN (около 122, кружок быстро краснеет и темнеет) и там замедляется до обычной скорости.
     * Мгновенного перескока на «сгорело» нет: игрок видит, почему нужно переворачивать.
     */
    public void advance(List<ItemStack> inputs, float perTick, int meatBurnGraceTicks, boolean simmering, boolean unstirred) {
        this.advance(inputs, perTick, meatBurnGraceTicks, simmering, unstirred, 0);
    }

    /**
     * Полный вариант. minDoneTicks: пол времени до «готово» для каждого ингредиента (томление в котле: 640 тиков при любой
     * нарезке и типе продукта), 0 = без пола.
     * <p>
     * Щит после «готово»: когда ингредиент впервые доходит до 90, он замирает на ровно 90 на {@link CookingModel#BURN_SHIELD_TICKS}
     * (55) тиков и только потом начинает идти к пережарке. Дальше скорость ограничена справедливым темпом
     * ({@link CookingModel#MAX_BURN_RATE}: путь 90 -> 140 не короче 10 секунд), поэтому мелкая нарезка не сгорает за доли секунды.
     */
    public void advance(List<ItemStack> inputs, float perTick, int meatBurnGraceTicks, boolean simmering, boolean unstirred,
                        int minDoneTicks) {
        float span = CookingModel.BURN_AT - CookingModel.PERFECT_MAX;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            ItemStack stack = inputs.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (this.graceLeft[i] > 0) {
                this.graceLeft[i]--; // идёт защита: готовность держится на месте
                continue;
            }
            // после «готово» (90) скорость задаёт форма нарезки: у цельного продукта своя, у нарезки время до сгорания короче на шаг
            float rate = cookRate(stack, perTick, minDoneTicks);
            boolean pastDone = this.progress[i] >= CookingModel.PERFECT_MIN;
            if (pastDone) {
                rate = Math.min(rate, CookingModel.MAX_BURN_RATE); // справедливый темп после «готово» для любой нарезки
            }
            boolean scorching = unstirred && pastDone && this.progress[i] < CookingModel.HALF_BURN;
            if (scorching) {
                // нарезка подгорает быстрее, цельный продукт держит обычную скорость, но и у нарезки подгорание не мгновенное
                float boosted = rate * (cutOf(stack) == null ? CookingModel.UNSTIRRED_BOOST_WHOLE : CookingModel.UNSTIRRED_BOOST);
                rate = Math.min(boosted, Math.max(rate, CookingModel.MAX_SCORCH_RATE));
            }
            if (meatBurnGraceTicks > 0 && this.progress[i] >= CookingModel.PERFECT_MAX
                    && IngredientRules.categoryOf(stack) == IngredientCategory.MEAT && rate > 0.0F) {
                rate *= span / (span + meatBurnGraceTicks * rate); // зона пережарки растягивается ровно на grace тиков
            }
            float before = this.progress[i];
            float next = Math.min(PROGRESS_CAP, Math.max(0.0F, before + rate));
            this.progress[i] = scorching ? Math.min(next, CookingModel.HALF_BURN) : next; // ускорение не перепрыгивает полусгоревшее состояние
            if (before < CookingModel.PERFECT_MIN && this.progress[i] >= CookingModel.PERFECT_MIN) {
                // ингредиент впервые дошёл до «готово»: встаёт ровно на 90 под щитом (не краснеет и не горит 55 тиков)
                this.progress[i] = CookingModel.PERFECT_MIN;
                this.graceLeft[i] = CookingModel.BURN_SHIELD_TICKS;
            }
            if (simmering && !this.simmered[i] && this.progress[i] >= CookingModel.PERFECT_MIN) {
                this.simmered[i] = true;
                this.graceLeft[i] = Math.max(this.graceLeft[i], SIMMER_GRACE_TICKS);
            }
        }
    }

    /** Ограничивает готовность каждого слота сверху (суп, который уваривается, а не пригорает). */
    public void limit(float max) {
        for (int i = 0; i < MAX_SLOTS; i++) {
            this.progress[i] = Math.min(this.progress[i], max);
        }
    }

    /** Средняя готовность по занятым слотам (общая «стадия» блюда для оценки и подсветки). */
    public float average(List<ItemStack> inputs) {
        float sum = 0.0F;
        int n = 0;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (!inputs.get(i).isEmpty()) {
                sum += this.progress[i];
                n++;
            }
        }
        return n == 0 ? 0.0F : sum / n;
    }

    /** Сколько слотов сгорело. */
    public int burned(List<ItemStack> inputs) {
        return count(inputs, CookingModel.BURN_AT, true);
    }

    /** Сколько слотов сгорело, не считая первых forgiven (сахар прощает до двух подгоревших ингредиентов). */
    public int burned(List<ItemStack> inputs, int forgiven) {
        return Math.max(0, this.burned(inputs) - Math.max(0, forgiven));
    }

    /**
     * Средняя готовность без прощённых сгоревших слотов: до forgiven самых сгоревших слотов не учитываются, чтобы они не тянули
     * блюдо в «пережарено» и «сгорело». Если простить нечего, это обычное среднее.
     */
    public float averageForgiving(List<ItemStack> inputs, int forgiven) {
        if (forgiven <= 0) {
            return this.average(inputs);
        }
        boolean[] skip = new boolean[MAX_SLOTS];
        int left = forgiven;
        while (left > 0) {
            int worst = -1;
            for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
                if (!skip[i] && !inputs.get(i).isEmpty() && this.progress[i] >= CookingModel.BURN_AT
                        && (worst < 0 || this.progress[i] > this.progress[worst])) {
                    worst = i;
                }
            }
            if (worst < 0) {
                break;
            }
            skip[worst] = true;
            left--;
        }
        float sum = 0.0F;
        int n = 0;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (!inputs.get(i).isEmpty() && !skip[i]) {
                sum += this.progress[i];
                n++;
            }
        }
        return n == 0 ? this.average(inputs) : sum / n;
    }

    /** Доля занятых слотов, которые дошли до «готово» в томлении (SimmeringLogic): 0..1. */
    public float simmeredShare(List<ItemStack> inputs) {
        int total = 0;
        int simmeredCount = 0;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (inputs.get(i).isEmpty()) {
                continue;
            }
            total++;
            if (this.simmered[i]) {
                simmeredCount++;
            }
        }
        return total == 0 ? 0.0F : (float) simmeredCount / total;
    }

    /** Доля занятых слотов, дошедших до идеала (90..110): 0..1. */
    public float idealShare(List<ItemStack> inputs) {
        int total = 0;
        int ideal = 0;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (inputs.get(i).isEmpty()) {
                continue;
            }
            total++;
            if (this.progress[i] >= CookingModel.PERFECT_MIN && this.progress[i] <= CookingModel.PERFECT_MAX) {
                ideal++;
            }
        }
        return total == 0 ? 0.0F : (float) ideal / total;
    }

    /** Сколько слотов прогрелось выше заданной готовности (своя граница пережарки у походного котла). */
    public int above(List<ItemStack> inputs, float threshold) {
        return count(inputs, threshold, false);
    }

    /** Сколько слотов пережарено (включая сгоревшие). */
    public int overcooked(List<ItemStack> inputs) {
        return count(inputs, CookingModel.PERFECT_MAX, false);
    }

    private int count(List<ItemStack> inputs, float from, boolean inclusive) {
        int n = 0;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (!inputs.get(i).isEmpty() && (inclusive ? this.progress[i] >= from : this.progress[i] > from)) {
                n++;
            }
        }
        return n;
    }

    public static int filled(List<ItemStack> inputs) {
        int n = 0;
        for (ItemStack stack : inputs) {
            if (!stack.isEmpty()) {
                n++;
            }
        }
        return n;
    }

    /** Готовность слотов целыми процентами для синхронизации с клиентом. */
    public int[] toPercents() {
        int[] out = new int[MAX_SLOTS];
        for (int i = 0; i < MAX_SLOTS; i++) {
            out[i] = Math.round(this.progress[i]);
        }
        return out;
    }

    public void load(int[] percents) {
        for (int i = 0; i < MAX_SLOTS; i++) {
            this.progress[i] = i < percents.length ? Math.min(PROGRESS_CAP, Math.max(0.0F, percents[i])) : 0.0F;
        }
    }

    // ---------------------------------------------------------------- скорость продукта

    /** Множитель скорости нагрева продукта: форма нарезки на тип продукта. */
    public static float speed(ItemStack stack) {
        // скорость ЦЕЛОГО исходного продукта: категория (мясо, овощ...) берётся по исходному продукту (categoryOf сам разрешает cut_food)
        return CookingModel.wholeRate(stack) * typeFactor(IngredientRules.categoryOf(stack));
    }

    /** Мясо и рыба готовятся дольше, овощи, фрукты и грибы быстрее. */
    /**
     * Скорость роста готовности слота за тик на всём пути (0 -> 90 «готово» и дальше). У целого продукта это обычная скорость.
     * У нарезки время до «готово» считается от времени ЦЕЛОГО того же продукта в тех же условиях (масло, крышка и огонь уже
     * входят в perTick): chunks доходит до 90 за 80% этого времени, а каждая следующая форма (strips, slices, julienne, diced,
     * minced) на ровно {@link CookingModel#CUT_STEP_TICKS} тиков (2.5 секунды) быстрее предыдущей. Темп одинаков на всём пути
     * готовности, поэтому более мелкая нарезка и подгорает пропорционально раньше. Один и тот же расчёт в вoке, горшке и котле.
     */
    private static float cookRate(ItemStack stack, float perTick, int minDoneTicks) {
        float wholeSpeed = speed(stack);
        if (perTick <= 0.0F || wholeSpeed <= 0.0F) {
            return perTick * wholeSpeed;
        }
        CutForm cut = cutOf(stack);
        float ticks = CookingModel.PERFECT_MIN / (perTick * wholeSpeed); // цельный продукт: обычная скорость, формулы нарезки его не касаются
        if (cut != null) {
            float coarsest = ticks * CookingModel.COARSEST_CUT_TIME_FRACTION; // chunks: 80% времени целого
            // каждая форма мельче на 50 тиков; если базовая готовка очень быстрая, шаг равномерно сжимается так, чтобы minced
            // дошёл ровно до MIN_COOK_TICKS, а все формы остались различимыми (а не слиплись в одно значение)
            float step = Math.min(CookingModel.CUT_STEP_TICKS,
                    Math.max(0.0F, (coarsest - CookingModel.MIN_COOK_TICKS) / CookingModel.CUT_STEPS));
            ticks = coarsest - step * cut.ordinal();
        }
        // овощи и фрукты (и вся их нарезка) готовятся на 40 тиков дольше, мясо (и его нарезка) на 40 тиков быстрее
        ticks += CookingModel.doneOffsetTicks(IngredientRules.categoryOf(stack));
        ticks = Math.max(CookingModel.MIN_COOK_TICKS, ticks);
        if (minDoneTicks > ticks) {
            ticks = minDoneTicks; // пол времени (томление в котле: не быстрее 32 секунд при любой нарезке)
        }
        return CookingModel.PERFECT_MIN / ticks;
    }

    private static float typeFactor(IngredientCategory category) {
        return switch (category) {
            case MEAT -> 0.8F;
            case FISH -> 0.9F;
            case VEGETABLE, FRUIT -> 1.15F;
            case FUNGUS -> 1.1F;
            default -> 1.0F;
        };
    }

    // ---------------------------------------------------------------- порча и штрафы

    /** Вес сырого и недоготовленного слота в доле порчи: на 40% мягче, чем у сгоревшего (тот идёт с полным весом 1.0). */
    public static final float RAW_WEIGHT = 0.6F;

    /**
     * Доля испорченного блюда в процентах: каждый сгоревший слот добавляет (100 - базовый риск) / N, где N — число
     * ингредиентов (1..9), а каждый сырой или недоготовленный слот только RAW_WEIGHT от этой доли (0.6 x). Базовый риск
     * 10% без масла и 5% с маслом или жиром.
     */
    public static float spoilage(int burned, int raw, int total, boolean fat) {
        if (total <= 0 || (burned <= 0 && raw <= 0)) {
            return 0.0F;
        }
        float risk = fat ? BASE_RISK_FAT : BASE_RISK_DRY;
        float weighted = burned + raw * RAW_WEIGHT;
        return Math.min(100.0F, weighted * (100.0F - risk) / total);
    }

    /** Порча только от сгоревших слотов (во время готовки недоготовленное ещё готовится). */
    public static float spoilage(int burned, int total, boolean fat) {
        return spoilage(burned, 0, total, fat);
    }

    /**
     * Штраф блюда за порчу. hungerLoss и hungerCap в «голодах» (1 голод = 2 очка еды); hungerCap &lt; 0 — без потолка;
     * toxic — отравление и тошнота; ruined — блюдо испорчено полностью (уголь).
     */
    public record Penalty(float hungerLoss, float hungerCap, boolean toxic, boolean ruined, boolean flavorNote) {
        public static final Penalty NONE = new Penalty(0.0F, -1.0F, false, false, false);

        public Penalty(float hungerLoss, float hungerCap, boolean toxic, boolean ruined) {
            this(hungerLoss, hungerCap, toxic, ruined, false);
        }

        /** Тот же штраф с дополнительным вычетом в голодах (разбавление супа, пережарка в горшке). */
        public Penalty plusLoss(float extraHunger) {
            return new Penalty(this.hungerLoss + extraHunger, this.hungerCap, this.toxic, this.ruined, this.flavorNote);
        }

        /** Применяет штраф к питательности в очках еды. */
        public float apply(float nutrition) {
            float result = nutrition - this.hungerLoss * 2.0F;
            if (this.hungerCap >= 0.0F) {
                result = Math.min(result, this.hungerCap * 2.0F);
            }
            return Math.max(0.0F, result);
        }
    }

    /**
     * Ступени штрафа: до 25% только лёгкая вкусовая заметка без потери голода; 25-40% = -1.0 голода (-2 очка еды);
     * 41-55% = -2.0 голода (-4 очка); 56-70% = не больше 2.5 голода и недолгая тошнота; больше 70% = испорченное блюдо.
     */
    public static Penalty penalty(float spoilage) {
        if (spoilage <= 0.0F) return Penalty.NONE;
        if (spoilage < 25.0F) return new Penalty(0.0F, -1.0F, false, false, true);
        if (spoilage < 41.0F) return new Penalty(1.0F, -1.0F, false, false);
        if (spoilage < 56.0F) return new Penalty(2.0F, -1.0F, false, false);
        if (spoilage <= 70.0F) return new Penalty(0.0F, 2.5F, true, false);
        return new Penalty(0.0F, 0.0F, true, true);
    }

    /** Сколько слотов недоготовлено (сырое мясо и недоваренное): готовность ниже порога «готово». */
    public int undercooked(List<ItemStack> inputs) {
        int n = 0;
        for (int i = 0; i < Math.min(inputs.size(), MAX_SLOTS); i++) {
            if (!inputs.get(i).isEmpty() && this.progress[i] < CookingModel.COOKED_FROM) {
                n++;
            }
        }
        return n;
    }

    /**
     * Штраф при выдаче блюда: сгоревшие ингредиенты идут с полным весом, сырые и недоготовленные с весом RAW_WEIGHT (0.6),
     * доля порчи считается по той же пропорциональной формуле. Один-два сырых ингредиента среди готовых больше не бьют по
     * питательности так жёстко.
     */
    public Penalty servingPenalty(List<ItemStack> inputs, boolean fat) {
        return this.servingPenalty(inputs, fat, 0);
    }

    /** То же, но без forgiven сгоревших ингредиентов (сахар: до 2 при составе меньше 5 ингредиентов). */
    public Penalty servingPenalty(List<ItemStack> inputs, boolean fat, int forgiven) {
        int burned = this.burned(inputs, forgiven);
        // сгоревший слот всегда выше порога готовности, поэтому сгоревшие и недоготовленные не пересекаются
        return penalty(spoilage(burned, this.undercooked(inputs), filled(inputs), fat));
    }

    /** Штраф во время готовки: только сгоревшие слоты (недоготовленное ещё готовится). fat = были масло или жир. */
    public Penalty penaltyFor(List<ItemStack> inputs, boolean fat) {
        return this.penaltyFor(inputs, fat, 0);
    }

    /** То же без forgiven прощённых сгоревших ингредиентов. */
    public Penalty penaltyFor(List<ItemStack> inputs, boolean fat, int forgiven) {
        return penalty(spoilage(this.burned(inputs, forgiven), filled(inputs), fat));
    }

    @Nullable
    public static CutForm cutOf(ItemStack stack) {
        return stack.get(ModComponents.CUT_FORM.get());
    }
}
