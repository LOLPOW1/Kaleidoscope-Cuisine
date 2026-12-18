package com.example.kaleidoscopecuisine.util;

import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModTags;
import com.example.kaleidoscopecuisine.cook.DrinkDetector;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.FlexPotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.FlexStockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.PotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.item.KitchenShovelItem;
import com.github.ysbbbbbb.kaleidoscopecookery.item.OilPotItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Строгая фильтрация того, что можно положить в вок и горшок для варки.
 * Разрешено только:
 *  0) любая нарезка (cut_food и всё с формой нарезки) — всегда;
 *  1) предметы-еда (компонент FOOD), в том числе нарезанные и из других модов;
 *  2) предметы из #kaleidoscope_cuisine:wok_ingredients (#c:foods, #minecraft:meat, #c:vegetables, #c:crops и т.д.);
 *  3) ингредиенты рецептов вока и горшка Kaleidoscope (сахар, яйца, специи — то, что рецепты и так требуют).
 * Любые другие предметы (сам вок, инструменты, блоки) не принимаются.
 */
public final class WokFilter {
    private static final Map<RecipeManager, Set<Item>> RECIPE_ITEMS = new WeakHashMap<>();

    public static boolean isAllowed(Level level, ItemStack stack) {
        if (stack.is(ModTags.INGREDIENT_BLACKLIST)) {
            return false; // чёрный список датапака: ни доска, ни сосуды такое не принимают
        }
        if (stack.is(ModTags.STUFFY) && !CuisineConfig.ENABLE_STUFFY_AND_FUNS.get()) {
            return false; // модуль Stuffy'n'Funs выключен конфигом: шуточные ингредиенты не готовятся
        }
        if (IngredientRules.isCut(stack)) {
            return true; // нарезка принимается безусловно: у исходного продукта может не быть ни FOOD, ни тегов
        }
        if (stack.isEmpty() || stack.is(TagMod.INGREDIENT_BLOCKLIST) || DrinkDetector.isDrink(stack)) {
            return false;
        }
        if (stack.is(ModTags.EGGS)) {
            return true; // яйца не еда сами по себе, но нужны для бёр-монте
        }
        if (stack.has(DataComponents.FOOD) || stack.is(ModTags.WOK_INGREDIENTS)) {
            return true;
        }
        return recipeItems(level).contains(stack.getItem());
    }

    /** Масло и то, чем его можно налить (по логике Kaleidoscope). */
    public static boolean isOilSource(ItemStack stack) {
        return stack.is(TagMod.OIL)
                || (stack.is(ModItems.KITCHEN_SHOVEL.get()) && KitchenShovelItem.hasOil(stack))
                || (stack.is(ModItems.OIL_POT.get()) && OilPotItem.hasOil(stack));
    }

    private static Set<Item> recipeItems(Level level) {
        RecipeManager manager = level.getRecipeManager();
        synchronized (RECIPE_ITEMS) {
            return RECIPE_ITEMS.computeIfAbsent(manager, WokFilter::collect);
        }
    }

    private static Set<Item> collect(RecipeManager manager) {
        Set<Item> items = new HashSet<>();
        for (RecipeHolder<PotRecipe> holder : manager.getAllRecipesFor(ModRecipes.POT_RECIPE)) {
            for (Ingredient ingredient : holder.value().ingredients()) {
                addAll(items, ingredient);
            }
        }
        for (RecipeHolder<FlexPotRecipe> holder : manager.getAllRecipesFor(ModRecipes.FLEX_POT_RECIPE)) {
            for (Ingredient ingredient : holder.value().ingredients()) {
                addAll(items, ingredient);
            }
        }
        for (RecipeHolder<StockpotRecipe> holder : manager.getAllRecipesFor(ModRecipes.STOCKPOT_RECIPE)) {
            for (Ingredient ingredient : holder.value().ingredients()) {
                addAll(items, ingredient);
            }
        }
        for (RecipeHolder<FlexStockpotRecipe> holder : manager.getAllRecipesFor(ModRecipes.FLEX_STOCKPOT_RECIPE)) {
            for (Ingredient ingredient : holder.value().ingredients()) {
                addAll(items, ingredient);
            }
        }
        return items;
    }

    private static void addAll(Set<Item> items, Ingredient ingredient) {
        for (ItemStack stack : ingredient.getItems()) {
            items.add(stack.getItem());
        }
    }

    private WokFilter() {}
}
