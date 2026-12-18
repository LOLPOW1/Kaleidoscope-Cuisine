package com.example.kaleidoscopecuisine.compat.jei;

import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.data.JuiceInfo;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Образцы предметов для примеров рецептов JEI. */
final class BreezeJeiSamples {
    /** Белый цвет жидкости: образец «любой сок» не привязан к конкретному плоду. */
    private static final int WHITE = 0xFFFFFF;

    /**
     * «Любой сок»: настоящая бутылка сока (рецепт подбирается тем же BreezeRecipes), но с белой жидкостью и общим названием,
     * чтобы было понятно, что подходит сок из чего угодно, а не только яблочный.
     */
    static ItemStack anyJuice() {
        ResourceLocation apple = ResourceLocation.withDefaultNamespace("apple");
        ItemStack juice = JuiceHelper.makeBottle(apple, JuiceHelper.dataFor(apple));
        juice.set(ModComponents.JUICE_INFO.get(), new JuiceInfo(apple, WHITE));
        juice.set(DataComponents.CUSTOM_NAME, Component.translatable("jei.kaleidoscope_cuisine.basin.any_juice").withStyle(Style.EMPTY.withItalic(false)));
        return juice;
    }

    /** Образец бутылки жира для поиска в JEI. */
    static ItemStack fat() {
        ResourceLocation beef = ResourceLocation.withDefaultNamespace("beef");
        return JuiceHelper.makeFatBottle(beef, JuiceHelper.dataFor(beef));
    }

    private BreezeJeiSamples() {}
}
