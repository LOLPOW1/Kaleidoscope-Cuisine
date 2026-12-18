package com.example.kaleidoscopecuisine.data;

/** Тип ингредиента для правил готовки. */
public enum IngredientCategory {
    VEGETABLE(1.2F),
    FISH(1.6F),
    GRAIN(1.0F),
    FRUIT(1.0F),
    FUNGUS(1.2F),
    /** Сырое мясо: требует хорошей прожарки, иначе даёт Hunger. */
    MEAT(2.0F),
    OTHER(1.0F);

    private final float nutritionFactor;

    IngredientCategory(float nutritionFactor) {
        this.nutritionFactor = nutritionFactor;
    }

    /** Множитель питательности при правильном приготовлении (сырое мясо становится «жареным»). */
    public float nutritionFactor() {
        return nutritionFactor;
    }
}
