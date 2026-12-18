package com.example.kaleidoscopecuisine.util;

import com.example.kaleidoscopecuisine.data.CutForm;

/** Данные нашей нарезки, добавляемые миксином к ChoppingBoardBlockEntity (доска Kaleidoscope). Читаются клиентским рендером. */
public interface CutBoardData {
    /** true = на доске наша нарезка (продукт без рецепта доски или базовый продукт с рецептом только у аддона). */
    boolean kcuisine$isOurs();

    /** Текущая форма нарезки (после каждого удара ножом — следующая). */
    CutForm kcuisine$currentForm();
}
