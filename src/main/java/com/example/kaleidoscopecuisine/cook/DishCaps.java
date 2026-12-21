package com.example.kaleidoscopecuisine.cook;

import com.example.kaleidoscopecuisine.data.LiquidFlavor;
import com.example.kaleidoscopecuisine.data.Technique;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * Потолки питательности и насыщения своего блюда по ступени мастерства (1 «окорочок» = 2 очка питательности):
 * <pre>
 * Обычное               11 питательности (5.5 окорочков)   6.0 насыщения
 * Хорошее               16 питательности (8 окорочков)    12.0 насыщения
 * Отличное и Шедевр     25 питательности (12.5 окорочков) 25.0 насыщения
 * </pre>
 * Потолок общий для всего, что блюдо даёт при употреблении: твёрдые ингредиенты (FoodProperties), налитые жидкости и специи
 * (LiquidFlavor: питательность, насыщение и extraSaturation). Выше потолка блюдо не поднимется ни от количества ингредиентов,
 * ни от добавок; ниже его блюдо опускают только штрафы за порчу. Блюда по рецептам Kaleidoscope потолок не затрагивает.
 */
public final class DishCaps {
    public static int maxNutrition(Technique tier) {
        return switch (tier) {
            case POOR -> 11;
            case GOOD -> 16;
            case EXCELLENT, MASTERPIECE -> 25;
        };
    }

    public static float maxSaturation(Technique tier) {
        return switch (tier) {
            case POOR -> 6.0F;
            case GOOD -> 12.0F;
            case EXCELLENT, MASTERPIECE -> 25.0F;
        };
    }

    /**
     * Небольшая прибавка ступени к сумме ингредиентов (малое блюдо высокого качества сытнее такого же «Обычного»). Заметно качество
     * действует через потолки выше, а не через множитель: раньше ступень умножала сумму на 0.3 / 0.6 / 0.9 / 1.2 и душила блюдо.
     */
    public static float tierBoost(Technique tier) {
        return switch (tier) {
            case POOR, GOOD -> 1.0F;
            case EXCELLENT -> 1.1F;
            case MASTERPIECE -> 1.2F;
        };
    }

    /**
     * Приводит готовое своё блюдо к потолкам его ступени: если твёрдая часть и добавки вместе их превышают, всё уменьшается
     * пропорционально. Безопасно вызывать повторно (после добавки специи или соуса): блюдо в пределах потолка не меняется.
     */
    public static void enforce(ItemStack dish) {
        if (!dish.is(ModItems.DISH.get())) {
            return;
        }
        Technique tier = dish.get(ModComponents.TECHNIQUE.get());
        FoodProperties food = dish.get(DataComponents.FOOD);
        if (tier == null || food == null) {
            return;
        }
        LiquidFlavor flavor = dish.get(ModComponents.LIQUID_FLAVOR.get());
        int flavorNutrition = flavor == null ? 0 : Math.max(0, flavor.nutrition());
        float flavorSaturation = flavor == null ? 0.0F : Math.max(0.0F, flavor.saturation());
        float flavorExtra = flavor == null ? 0.0F : Math.max(0.0F, flavor.extraSaturation());

        int capNutrition = maxNutrition(tier);
        float capSaturation = maxSaturation(tier);
        int totalNutrition = food.nutrition() + flavorNutrition;
        float totalSaturation = food.saturation() + flavorSaturation + flavorExtra;
        if (totalNutrition <= capNutrition && totalSaturation <= capSaturation + 1.0E-4F) {
            return;
        }

        int newFoodNutrition = food.nutrition();
        int newFlavorNutrition = flavorNutrition;
        if (totalNutrition > capNutrition) {
            float k = capNutrition / (float) totalNutrition;
            newFoodNutrition = Math.max(1, (int) Math.floor(food.nutrition() * k));
            newFlavorNutrition = Math.max(0, Math.min(flavorNutrition, capNutrition - newFoodNutrition));
        }
        float newFoodSaturation = food.saturation();
        float newFlavorSaturation = flavorSaturation;
        float newFlavorExtra = flavorExtra;
        if (totalSaturation > capSaturation) {
            float k = capSaturation / totalSaturation;
            newFoodSaturation = Math.max(0.1F, food.saturation() * k);
            newFlavorSaturation = flavorSaturation * k;
            newFlavorExtra = flavorExtra * k;
        }
        dish.set(DataComponents.FOOD, new FoodProperties(newFoodNutrition, newFoodSaturation, food.canAlwaysEat(), food.eatSeconds(),
                food.usingConvertsTo(), food.effects()));
        if (flavor != null) {
            dish.set(ModComponents.LIQUID_FLAVOR.get(), new LiquidFlavor(flavor.effects(), newFlavorNutrition, newFlavorSaturation,
                    flavor.nutritionCap(), newFlavorExtra, flavor.additivePoints(), flavor.maxTicksOverride()));
        }
    }

    private DishCaps() {}
}
