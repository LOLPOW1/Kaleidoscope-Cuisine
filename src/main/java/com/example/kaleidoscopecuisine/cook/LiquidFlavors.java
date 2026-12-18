package com.example.kaleidoscopecuisine.cook;

import java.util.List;

/** Общие для вока и горшка вспомогательные расчёты по налитым жидкостям (сводку добавок вкуса с бюджетом очков делает {@link AdditiveBudget}). */
public final class LiquidFlavors {
    /** Сколько разных жидкостей (кроме воды) налито: основа «насыщенности» блюда. */
    public static int distinctCustom(List<LiquidEntry> liquids) {
        return (int) liquids.stream().filter(e -> e.kind() != LiquidKind.WATER).map(LiquidEntry::key).distinct().count();
    }

    private LiquidFlavors() {}
}
