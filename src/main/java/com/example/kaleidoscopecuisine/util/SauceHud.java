package com.example.kaleidoscopecuisine.util;

import net.minecraft.world.item.ItemStack;

/**
 * Состояние соуса в воке для бокового HUD. icon — готовый соус (вместо сырых ингредиентов), stirFraction — доля верных
 * помешиваний (0..1), spoil — порча (0..1; у готового соуса доля времени, ушедшего на сбор), ready — соус загустел и его
 * можно зачерпнуть, flash — краткая красная вспышка ошибки (1 -> 0 за секунду), resting — идёт пауза эмульгирования между пятёрками помешиваний.
 */
public record SauceHud(ItemStack icon, float stirFraction, float spoil, boolean ready, boolean resting, float flash) {}
