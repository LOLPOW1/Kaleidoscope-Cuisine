package com.example.kaleidoscopecuisine.cook;

import java.util.List;

/**
 * Томление: отдельное правило, независимое от обычной жарки и варки. Условия те же для вока и Полевой кухни (котла):
 * ровно один слой жидкости и крышка сверху. Готовка начинается как обычная и сама переходит в томление, когда оба условия
 * выполнены (и возвращается к обычной, когда крышку сняли или слой добавили или выкипел).
 * <ul>
 * <li>Вок: ровно 1 слой любой жидкости (масляный слой тоже жидкость, слои вытопленного жира не считаются) и крышка.</li>
 * <li>Котёл: ровно 1 слой воды и крышка (масло на скорость не влияет).</li>
 * </ul>
 * Скорость томления в обоих сосудах в {@link #SPEED_DIVISOR} раза ниже обычной готовки с жидкостью. В котле каждый
 * ингредиент к тому же доходит до «готово» не быстрее {@link #CAULDRON_MIN_TICKS_TO_DONE} тиков при любой нарезке и типе.
 */
public final class SimmeringLogic {
    /** Во сколько раз томление медленнее обычной готовки с жидкостью (скорость делится на это число). */
    public static final float SPEED_DIVISOR = 2.5F;
    /** Множитель скорости томления: 1 / 2.5. */
    public static final float SPEED_FACTOR = 1.0F / SPEED_DIVISOR;
    /** Пол времени томления в котле: 32 секунды (640 тиков) до «готово» (90) у любого ингредиента. */
    public static final int CAULDRON_MIN_TICKS_TO_DONE = 32 * 20;
    /**
     * Как часто выкипает слой воды в котле при томлении (1.5 минуты, 1800 тиков на слой). Томление в 2.5 раза медленнее обычной готовки, поэтому единственный слой
     * должен жить дольше, чем у обычной варки (иначе вода кончалась бы раньше, чем что-нибудь дойдёт до «готово»).
     */
    public static final int CAULDRON_EVAPORATION_TICKS = 90 * 20;

    /** Вок томит блюдо: ровно один слой жидкости и крышка. */
    public static boolean wokSimmers(int liquidLayers, boolean lid) {
        return lid && liquidLayers == 1;
    }

    /** Котёл томит блюдо: ровно один слой воды и крышка. */
    public static boolean cauldronSimmers(int waterLayers, boolean lid) {
        return lid && waterLayers == 1;
    }

    /** Скорость готовки в томлении: обычная скорость с жидкостью, делённая на {@link #SPEED_DIVISOR}. */
    public static float slow(float standardRate) {
        return standardRate / SPEED_DIVISOR;
    }

    /** Пол времени до «готово» для сосуда (в тиках), 0 = без пола. Пол есть только у котла и только при томлении. */
    public static int minTicksToDone(boolean cauldron, boolean simmering) {
        return cauldron && simmering ? CAULDRON_MIN_TICKS_TO_DONE : 0;
    }

    /** Сколько слоёв жидкости (кроме вытопленного жира) в списке жидкостей вока. */
    public static int liquidLayers(List<LiquidEntry> liquids) {
        int layers = 0;
        for (LiquidEntry entry : liquids) {
            if (!entry.isFat()) {
                layers++;
            }
        }
        return layers;
    }

    private SimmeringLogic() {}
}
