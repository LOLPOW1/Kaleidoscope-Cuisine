package com.example.kaleidoscopecuisine.util;

import com.example.kaleidoscopecuisine.cook.Seasoning;

/**
 * Сосуд, в который во время готовки можно добавить приправы (вок, горшок, котёл): Shift + ПКМ соусом или Спецмолом и
 * рубленая зелень. Реализуют миксины вока и горшка и FieldCauldronBlockEntity; логику клика ведёт SeasoningEvents.
 */
public interface SeasoningVessel {
    /** Приправы, добавленные в сосуд за эту готовку. */
    Seasoning kcuisine$seasoning();

    /** Можно ли сейчас добавить приправу: идёт готовка обычного блюда (не соус и не варенье). */
    boolean kcuisine$canSeasonNow();

    /** Средняя готовность ингредиентов (0..100+): рубленая зелень до 90 добавлена «рано». */
    float kcuisine$cookProgress();

    /** Сладкое блюдо (сахар, мёд, варенье): рубленую зелень в него класть нельзя. */
    boolean kcuisine$isSweetDish();

    /** Есть ли приправа, которая считается усилием повара (для оценки качества). */
    boolean kcuisine$hasSeasoning();

    /** Сохранить и отправить клиенту изменённое состояние сосуда. */
    void kcuisine$seasoningChanged();
}
