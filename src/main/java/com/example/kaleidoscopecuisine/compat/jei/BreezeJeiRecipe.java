package com.example.kaleidoscopecuisine.compat.jei;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Базовый рецепт «Бриза» для JEI (без начинки): у каждого входного слота список вариантов, которые JEI листает, тара и
 * список результатов, согласованный по порядку с вариантами (например, все фрукты и смузи из каждого).
 */
public record BreezeJeiRecipe(List<List<ItemStack>> inputs, ItemStack container, List<ItemStack> outputs) {}
