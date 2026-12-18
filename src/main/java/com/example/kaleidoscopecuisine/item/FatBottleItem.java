package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.data.JuiceInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Бутылка жира, вытопленного из мяса в соковыжималке. Не пьётся: жир льют в вок слоями (Liquid.fromStack),
 * пустая бутылка возвращается автоматически (craftRemainder).
 */
public class FatBottleItem extends Item {
    public FatBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        JuiceInfo info = stack.get(ModComponents.JUICE_INFO.get());
        if (info != null) {
            return Component.translatable("item.kaleidoscope_cuisine.fat_bottle.named",
                    BuiltInRegistries.ITEM.get(info.source()).getDescription());
        }
        return super.getName(stack);
    }
}
