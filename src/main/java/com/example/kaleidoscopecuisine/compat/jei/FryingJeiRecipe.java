package com.example.kaleidoscopecuisine.compat.jei;

/** Показ жарки в жире для JEI: deep = false жарка в 1-3 слоях жира, deep = true фритюр в 4-5 слоях. */
public record FryingJeiRecipe(boolean deep) {}
