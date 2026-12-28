package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModEffects;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.Quality;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import com.example.kaleidoscopecuisine.util.CookeryQualityHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Эффект «Тепло» (kaleidoscope_cookery:warmth) за два высших уровня качества блюда: «Превосходно» (SUPERB) даёт 2 минуты,
 * «Отлично» (EXCELLENT) одну. Эффект добавляется в добавку вкуса блюда и применяется при употреблении, так же как у
 * специй и соусов (в том числе при откусывании поставленного блюда).
 */
public final class QualityWarmth {
    private static final int SUPERB_TICKS = 2 * 60 * 20;
    private static final int EXCELLENT_TICKS = 60 * 20;

    /** Длительность эффекта для уровня качества, 0 для остальных. */
    static int ticksFor(Quality quality) {
        return switch (quality) {
            case SUPERB -> SUPERB_TICKS;
            case EXCELLENT -> EXCELLENT_TICKS;
            default -> 0;
        };
    }

    /** Добавляет «Тепло» к готовому блюду, если его качество входит в два высших. */
    public static void apply(ItemStack dish) {
        if (!CookeryQualityHelper.hasQuality(dish)) {
            return;
        }
        int ticks = ticksFor(CookeryQualityHelper.getQuality(dish));
        if (ticks <= 0) {
            return;
        }
        LiquidFlavor old = dish.get(ModComponents.LIQUID_FLAVOR.get());
        List<MobEffectInstance> effects = new ArrayList<>();
        if (old != null) {
            old.effects().forEach(e -> effects.add(new MobEffectInstance(e)));
        }
        effects.add(new MobEffectInstance(ModEffects.WARMTH, ticks, 0));
        List<MobEffectInstance> merged = FoodEffects.merge(effects);
        // «Тепло» не добавка и очков бюджета не тратит: счётчик жидкостей, специй и соусов сохраняется как есть
        dish.set(ModComponents.LIQUID_FLAVOR.get(), old == null ? new LiquidFlavor(merged, 0, 0.0F, -1) : old.withEffects(merged));
    }

    private QualityWarmth() {}
}
