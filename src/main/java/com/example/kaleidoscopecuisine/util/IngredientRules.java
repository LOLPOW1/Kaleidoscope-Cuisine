package com.example.kaleidoscopecuisine.util;

import com.example.kaleidoscopecuisine.data.IngredientCategory;
import com.example.kaleidoscopecuisine.cook.DrinkDetector;
import com.example.kaleidoscopecuisine.init.CuisineConfig;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import com.example.kaleidoscopecuisine.init.ModTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;

/** Единственное место, где решается, чем является предмет с точки зрения мода. */
public final class IngredientRules {
    /** Можно ли резать видами нарезки: входит в #choppable и не в #excluded. */
    public static boolean isChoppable(ItemStack stack) {
        return !stack.isEmpty() && !isStuffyRestricted(stack) && stack.is(ModTags.CHOPPABLE) && !stack.is(ModTags.EXCLUDED);
    }

    /**
     * Шуточные ингредиенты Stuffy'n'Funs (TNT, порох, жемчуг Края, панцирь шалкера, щиток черепахи...) нельзя ни нарезать, ни
     * выжимать: они идут в сосуд только целиком. Исключение: плод хоруса, он режется и выжимается как обычный продукт.
     */
    public static boolean isStuffyRestricted(ItemStack stack) {
        return !stack.isEmpty() && stack.is(ModTags.STUFFY) && !stack.is(net.minecraft.world.item.Items.CHORUS_FRUIT);
    }

    /**
     * Мука (в том числе create:wheat_flour и любая из #c:flours): сама по себе не даёт эффектов и не поднимает качество, она
     * лишь основа теста. Опознаётся по тегу flour или по слову flour в id предмета.
     */
    public static boolean isFlour(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.is(ModTags.FLOUR) || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("flour");
    }

    /** Сладкое блюдо: есть сахар, мёд или основа варенья (рубленая зелень в десерты не кладётся). */
    public static boolean isSweet(java.util.List<ItemStack> ingredients) {
        for (ItemStack stack : ingredients) {
            ItemStack source = com.example.kaleidoscopecuisine.item.CutFoodItem.resolve(stack);
            if (!source.isEmpty() && (source.is(ModTags.SUGARS) || source.is(ModTags.JAM_SUGAR) || source.is(ModTags.JAM_HONEY)
                    || source.is(net.minecraft.world.item.Items.HONEY_BOTTLE) || source.is(net.minecraft.world.item.Items.COCOA_BEANS))) {
                return true;
            }
        }
        return false;
    }

    /** Нарезка: наш cut_food либо любой предмет с формой нарезки (компонент cut_type), в том числе результаты досок Kaleidoscope. */
    public static boolean isCut(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(ModItems.CUT_FOOD.get()) || stack.has(ModComponents.CUT_FORM.get()));
    }

    /**
     * Единое правило для вока, горшка и соковыжималки: любая еда или ингредиент (ваниль, Kaleidoscope, моды),
     * кроме готовых блюд (наши блюда и блюда с качеством Kaleidoscope). Нарезка принимается всегда и безусловно,
     * независимо от тегов и компонентов исходного продукта (лапша, золотая морковь и т.п.).
     */
        public static boolean isIngredient(Level level, ItemStack stack) {
        if (stack.is(ModTags.INGREDIENT_BLACKLIST)) {
            return false;
        }
        if (stack.is(ModTags.STUFFY) && !CuisineConfig.ENABLE_STUFFY_AND_FUNS.get()) {
            return false; // модуль Stuffy'n'Funs выключен конфигом
        }
        if (isStuffyRestricted(stack)) {
            return false; // доска и таз не принимают шуточные ингредиенты (кроме плода хоруса): они только целиком в сосуд
        }
        if (isCut(stack)) {
            return true;
        }
        if (DrinkDetector.isDrink(stack)) {
            return false; // напитки не режутся и не выжимаются: их наливают как жидкость
        }
        if (stack.isEmpty() || stack.is(ModItems.DISH.get()) || stack.has(ModComponents.DISH_INFO.get())
                || hasCookeryQuality(stack)) {
            return false;
        }
        return com.example.kaleidoscopecuisine.util.WokFilter.isAllowed(level, stack);
    }
 private static boolean hasCookeryQuality(ItemStack stack) {
     var type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(
             ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "quality"));
     return type != null && stack.has(type);
 }
    public static IngredientCategory categoryOf(ItemStack stack) {
        stack = com.example.kaleidoscopecuisine.item.CutFoodItem.resolve(stack); // нарезка наследует категорию (и время готовки) исходного продукта
        if (stack.isEmpty()) {
            return IngredientCategory.OTHER;
        }
        if (stack.is(ModTags.GRAINS)) {
            return IngredientCategory.GRAIN;
        }
        if (stack.is(ModTags.EXCLUDED)) {
            return IngredientCategory.OTHER;
        }
        if (stack.is(ModTags.FISH)) {
            return IngredientCategory.FISH;
        }
        if (stack.is(ModTags.RAW_MEATS)) {
            return IngredientCategory.MEAT;
        }
        if (stack.is(ModTags.VEGETABLES)) {
            return IngredientCategory.VEGETABLE;
        }
        if (stack.is(ModTags.FRUITS)) {
            return IngredientCategory.FRUIT;
        }
        if (stack.is(ModTags.FUNGI)) {
            return IngredientCategory.FUNGUS;
        }
        return IngredientCategory.OTHER;
    }

    private IngredientRules() {}
}
