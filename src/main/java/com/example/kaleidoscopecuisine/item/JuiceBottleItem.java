package com.example.kaleidoscopecuisine.item;

import com.example.kaleidoscopecuisine.data.JuiceInfo;
import com.example.kaleidoscopecuisine.init.ModComponents;
import com.example.kaleidoscopecuisine.juice.JuiceHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Бутылка сока. Еда и эффекты берутся из компонента FOOD, который выставляет JuiceHelper#makeBottle. */
public class JuiceBottleItem extends Item {
    public JuiceBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    /** Сок с флагом lethal (иглобрюх) убивает выпившего мгновенно: урон genericKill обходит тотемы и защиту, и в чате появляется сообщение о смерти. */
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        JuiceInfo info = stack.get(ModComponents.JUICE_INFO.get());
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && info != null) {
            var data = JuiceHelper.get(info.source()); // запись data map: переопределения (lethal)
            if (data != null && data.lethal()) {
                // смертельный урон «убить» с сообщением о смерти: обходит броню, защиту и тотемы бессмертия
                entity.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                if (entity.isAlive()) {
                    entity.kill();
                }
            }
        }
        return result;
    }

    @Override
    public Component getName(ItemStack stack) {
        JuiceInfo info = stack.get(ModComponents.JUICE_INFO.get());
        if (info != null) {
            Item source = BuiltInRegistries.ITEM.get(info.source());
            return Component.translatable("item.kaleidoscope_cuisine.juice_bottle.named", source.getDescription());
        }
        return super.getName(stack);
    }
}
