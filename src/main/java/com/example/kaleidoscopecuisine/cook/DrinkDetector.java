package com.example.kaleidoscopecuisine.cook;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;

/**
 * Определяет напитки из любых модов (вино, сидр, чай, молоко): анимация питья или еда, после которой остаётся
 * бутылка/ведро. Напитки не режутся, не выжимаются и не кладутся в вок как ингредиенты, а льются как жидкость.
 */
public final class DrinkDetector {
    public static boolean isDrink(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getUseAnimation() == UseAnim.DRINK) {
            return true;
        }
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null && food.usingConvertsTo().map(DrinkDetector::isLiquidContainer).orElse(false);
    }

    private static boolean isLiquidContainer(ItemStack container) {
        return container.is(Items.GLASS_BOTTLE) || container.is(Items.BUCKET);
    }

    /** Пустая тара, которая возвращается после переливания (из еды, остатка крафта или стеклянная бутылка). */
    public static ItemStack container(ItemStack drink) {
        FoodProperties food = drink.get(DataComponents.FOOD);
        if (food != null && food.usingConvertsTo().isPresent()) {
            return food.usingConvertsTo().get().copy();
        }
        ItemStack remainder = drink.getCraftingRemainingItem();
        if (!remainder.isEmpty()) {
            return remainder;
        }
        return drink.getUseAnimation() == UseAnim.DRINK ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY;
    }

    private DrinkDetector() {}
}
