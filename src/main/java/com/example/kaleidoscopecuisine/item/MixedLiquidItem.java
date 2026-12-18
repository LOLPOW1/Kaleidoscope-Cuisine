package com.example.kaleidoscopecuisine.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/** Бутылка смешанной жидкости из таза. Еда и эффекты берутся из FOOD, который выставляет MixedLiquid#toBottle. */
public class MixedLiquidItem extends Item {
    public MixedLiquidItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }
}
