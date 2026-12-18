package com.example.kaleidoscopecuisine.cook;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Признаки приготовления, которые запоминаются в DishInfo.traits и по которым строится описание вкуса в подсказке. */
public final class DishTraits {
    /** Готовили на масле или жире. */
    public static final int OILED = 1;
    /** Без масла и жира. */
    public static final int DRY = 2;
    /** Помешивали меньше минимума. */
    public static final int UNDERSTIRRED = 4;
    /** Мелкая однородная нарезка или контраст форм (бонус нарезки). */
    public static final int FINE_CUTS = 8;
    /** Налита жидкость (бульон). */
    public static final int LIQUID = 16;
    /** Среди ингредиентов были недоготовленные (порча до 25%): только лёгкая заметка во вкусе, без потери питательности. */
    public static final int UNDERDONE = 32;
    /** Блюдо недоготовлено: сырой статус, но ингредиенты уже тронуты огнём (для описания «недоготовленное»). */
    public static final int UNDERCOOKED = 64;
    /** Баланда из котла (меньше 5 ингредиентов): своё описание в справочнике. */
    public static final int GRUEL = 128;

    public static int of(List<ItemStack> filled, boolean oiled, boolean understirred, boolean liquid) {
        int traits = oiled ? OILED : DRY;
        if (understirred) {
            traits |= UNDERSTIRRED;
        }
        if (CookScoring.cutBonus(filled) > 0.0F) {
            traits |= FINE_CUTS;
        }
        if (liquid) {
            traits |= LIQUID;
        }
        return traits;
    }

    public static boolean has(int traits, int flag) {
        return (traits & flag) != 0;
    }

    private DishTraits() {}
}
