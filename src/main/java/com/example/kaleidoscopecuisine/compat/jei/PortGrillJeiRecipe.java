package com.example.kaleidoscopecuisine.compat.jei;

import net.minecraft.world.item.ItemStack;

/** Рецепт Порт-Гриля для JEI: жидкое тесто превращается в вафлю (по редстоун-сигналу, 5 секунд). */
public record PortGrillJeiRecipe(ItemStack batter, ItemStack waffle) {}
