package com.example.kaleidoscopecuisine.util;

/**
 * Данные нашей системы варки, добавляемые миксином к StockpotBlockEntity (горшок Kaleidoscope).
 * Клиенту доступны ступень готовности, готовность каждого ингредиента в процентах (для индикаторов у прицела) и доля воды.
 */
public interface StockpotData {
    /** Варится варенье (для анимации: густая масса вращается медленнее). Передаётся клиенту. */
    boolean kcuisine$isJam();

    /** Готовность ингредиента в слоте в процентах шкалы CookingModel (0 при простое); синхронизируется клиенту для индикаторов. */
    int kcuisine$getSlotProgress(int slot);

    /** Ступень готовности (CookingModel.STAGE_*); 0 вне варки и готового блюда. */
    int kcuisine$getStage();

    /** Идёт варка по нашей системе (статус COOKING). */
    boolean kcuisine$isCooking();

    /** Блюдо сгорело (готовый, но сожжённый результат). */
    boolean kcuisine$isBurnt();

    /** Доля жидкости (вода + налитые жидкости) 0..1 для рендера уровня; вне варки и для не-водяной основы = 1. */
    float kcuisine$getWaterFraction();

    /** Слои обычной воды (без налитых жидкостей); вне варки — полный объём. */
    int kcuisine$getWaterLayers();

    /** Налитые пользовательские жидкости (мёд, соки соковыжималки, молоко и т.д.): цвет и вкус блюда. */
    java.util.List<com.example.kaleidoscopecuisine.cook.LiquidEntry> kcuisine$getLiquids();
}
