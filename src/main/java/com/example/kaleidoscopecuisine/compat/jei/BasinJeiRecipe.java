package com.example.kaleidoscopecuisine.compat.jei;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Рецепт Таза для JEI: что кладут (списки листаются парами), что получается и как (Kind).
 * JUICE: ингредиент давят прыжками или поршнем, FAT: вода и мясо над огнём, SALT: вода над огнём.
 */
public record BasinJeiRecipe(Kind kind, List<ItemStack> inputs, List<ItemStack> extras, List<ItemStack> outputs) {
    public enum Kind { JUICE, FAT, SALT }
}
