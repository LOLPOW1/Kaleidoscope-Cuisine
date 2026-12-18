package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.data.CutForm;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.init.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Нарезка любого продукта (6 форм: chunks / strips / slices / julienne / diced / minced).
 * Модель — серый односторонний шаблон формы; цвет — из данных продукта или по текстуре (см. IngredientColors).
 * В воке такая нарезка при старте готовки «разворачивается» в исходный продукт с cut_type (resolve),
 * поэтому рецепты Kaleidoscope, качество и оценка блюда работают как обычно.
 */
public class CutFoodItem extends Item {
    public CutFoodItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(ItemStack source, CutForm cut) {
        ItemStack out = new ItemStack(ModItems.CUT_FOOD.get());
        out.set(ModComponents.CUT_SOURCE.get(), BuiltInRegistries.ITEM.getKey(source.getItem()));
        out.set(ModComponents.CUT_FORM.get(), cut);
        FoodProperties food = source.get(DataComponents.FOOD);
        if (food != null) {
            out.set(DataComponents.FOOD, food);
        }
        return out;
    }

    /** Исходный продукт с cut_type; для любого другого предмета возвращает его же. */
    public static ItemStack resolve(ItemStack stack) {
        if (!stack.is(ModItems.CUT_FOOD.get())) {
            return stack;
        }
        ResourceLocation sourceId = stack.get(ModComponents.CUT_SOURCE.get());
        if (sourceId == null || !BuiltInRegistries.ITEM.containsKey(sourceId)) {
            return stack; // источник из удалённого мода: остаётся сама нарезка, а не пустой стек
        }
        ItemStack source = new ItemStack(BuiltInRegistries.ITEM.get(sourceId), stack.getCount());
        CutForm cut = stack.get(ModComponents.CUT_FORM.get());
        if (cut != null) {
            source.set(ModComponents.CUT_FORM.get(), cut);
        }
        return source;
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation sourceId = stack.get(ModComponents.CUT_SOURCE.get());
        CutForm cut = stack.get(ModComponents.CUT_FORM.get());
        if (sourceId == null || cut == null) {
            return super.getName(stack);
        }
        return Component.translatable("item.kaleidoscope_cuisine.cut_food." + cut.getSerializedName(),
                BuiltInRegistries.ITEM.get(sourceId).getDescription());
    }
}
