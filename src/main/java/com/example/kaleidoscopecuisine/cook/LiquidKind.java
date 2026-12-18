package com.example.kaleidoscopecuisine.cook;

public enum LiquidKind {
    /** Вода из бутылки. */
    WATER,
    /** Сок нашей соковыжималки (ключ — предмет-источник). */
    JUICE,
    /** Жир из бутылки (ключ — мясо-источник): слои жира в воке, 1-3 как масло, 4-5 — фритюр. */
    FAT,
    /** Предмет из data map kaleidoscope_cuisine:liquid (ключ — id предмета). */
    ITEM
}
